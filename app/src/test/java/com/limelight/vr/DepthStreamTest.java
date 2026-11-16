package com.limelight.vr;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class DepthStreamTest {
    /** A record as docs/PROTOCOL.md (v3) lays it out. */
    private static byte[] record(int width, int height, long seq, long unixMs, int length, byte fill) {
        ByteBuffer b = ByteBuffer.allocate(DepthStream.HEADER_BYTES + Math.max(0, length)).order(ByteOrder.LITTLE_ENDIAN);
        b.put("VRD3".getBytes(StandardCharsets.US_ASCII)).putShort((short) width).putShort((short) height)
                .putInt((int) seq).putLong(unixMs).putInt(length);
        for (int i = 0; i < length; i++) {
            b.put(i == 0 ? (byte) 255 : fill);
        }
        return b.array();
    }

    private static byte[] join(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            out.write(p);
        }
        return out.toByteArray();
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    public void recordsAreReadOneAfterAnother() throws IOException {
        InputStream in = new ByteArrayInputStream(join(record(192, 108, 1, 1794800000123L, 192 * 108, (byte) 7),
                record(16, 9, 2, 1794800000156L, 144, (byte) 200)));
        DepthStream.Map a = DepthStream.readMap(in);
        assertEquals(192, a.width);
        assertEquals(108, a.height);
        assertEquals(1, a.seq);
        assertEquals(1794800000123L, a.unixMs);
        assertEquals(192 * 108, a.data.length);
        // 255 is nearest; bytes are unsigned
        assertEquals(255, a.data[0] & 0xFF);
        assertEquals(7, a.data[1]);
        DepthStream.Map b = DepthStream.readMap(in);
        assertEquals(2, b.seq);
        assertEquals(200, b.data[143] & 0xFF);
        // A clean end between two records
        assertNull(DepthStream.readMap(in));
    }

    @Test
    public void brokenRecordsAreRefused() throws IOException {
        byte[] good = record(32, 18, 1, 5, 32 * 18, (byte) 1);
        byte[] wrongMagic = good.clone();
        wrongMagic[3] = '2';
        byte[][] bad = {wrongMagic, record(32, 18, 1, 5, 32 * 18 - 1, (byte) 1), record(8, 18, 1, 5, 8 * 18, (byte) 1),
                record(32, 4, 1, 5, 32 * 4, (byte) 1), record(600, 18, 1, 5, 600 * 18, (byte) 1),
                java.util.Arrays.copyOf(good, good.length - 10), java.util.Arrays.copyOf(good, 10)};
        for (byte[] b : bad) {
            try {
                DepthStream.readMap(new ByteArrayInputStream(b));
                fail("accepted a broken record of " + b.length + " bytes");
            } catch (IOException expected) {
                // refused
            }
        }
    }

    /** What a host build of 16 Nov 2026 sent: one record's header overwritten with map data, the rest intact. */
    @Test
    public void aBrokenRecordIsSkippedAndTheNextOneRead() throws IOException {
        byte[] broken = record(192, 108, 135, 3, 192 * 108, (byte) 0x59);
        java.util.Arrays.fill(broken, 0, DepthStream.HEADER_BYTES, (byte) 0x58);
        InputStream in = new ByteArrayInputStream(join(record(192, 108, 134, 2, 192 * 108, (byte) 1), broken,
                record(192, 108, 136, 4, 192 * 108, (byte) 2)));
        long[] skipped = {0};
        assertEquals(134, DepthStream.readMapResync(in, skipped).seq);
        assertEquals(0, skipped[0]);
        assertEquals(136, DepthStream.readMapResync(in, skipped).seq);
        assertEquals(broken.length, skipped[0]);
        assertNull(DepthStream.readMapResync(in, skipped));
        // Garbage with no record in it ends as an error, not a hang
        try {
            DepthStream.readMapResync(new ByteArrayInputStream(new byte[100]), null);
            fail("read a record from garbage");
        } catch (IOException expected) {
            // the stream ended while looking
        }
    }

    @Test
    public void theResponseHeadSaysWhatFollows() throws IOException {
        InputStream in = new ByteArrayInputStream(join(
                ascii("HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nConnection: close\r\n\r\n"),
                record(16, 9, 1, 1, 144, (byte) 3)));
        DepthStream.Head head = DepthStream.readHead(in);
        assertEquals(200, head.status);
        assertFalse(head.chunked);
        // The head is read up to its empty line and no further
        assertEquals(1, DepthStream.readMap(DepthStream.body(in, head)).seq);

        assertEquals(404, DepthStream.readHead(new ByteArrayInputStream(ascii("HTTP/1.1 404 Not Found\r\n\r\n"))).status);
        assertEquals(503, DepthStream.readHead(new ByteArrayInputStream(
                ascii("HTTP/1.1 503 Service Unavailable\r\nContent-Type: text/plain\r\n\r\nno model"))).status);
        for (String notHttp : new String[] {"VRD3\r\n\r\n", "HTTP/1.1 OK\r\n\r\n", "HTTP/1.1 200 OK\r\nContent-Type: x"}) {
            try {
                DepthStream.readHead(new ByteArrayInputStream(ascii(notHttp)));
                fail("accepted " + notHttp);
            } catch (IOException expected) {
                // refused
            }
        }
    }

    /** A host built on a stock HTTP server sends a body without a length in chunks. */
    @Test
    public void aChunkedBodyReadsTheSame() throws IOException {
        byte[] one = record(16, 9, 1, 11, 144, (byte) 9), two = record(16, 9, 2, 22, 144, (byte) 8);
        byte[] all = join(one, two);
        // Chunks that don't line up with the records: 100 bytes, the rest, then the end
        byte[] chunked = join(ascii("HTTP/1.1 200 OK\r\ntransfer-encoding: Chunked\r\n\r\n"),
                ascii(Integer.toHexString(100) + "\r\n"), java.util.Arrays.copyOfRange(all, 0, 100), ascii("\r\n"),
                ascii(Integer.toHexString(all.length - 100) + ";ext=1\r\n"),
                java.util.Arrays.copyOfRange(all, 100, all.length), ascii("\r\n0\r\n\r\n"));
        InputStream in = new ByteArrayInputStream(chunked);
        DepthStream.Head head = DepthStream.readHead(in);
        assertTrue(head.chunked);
        InputStream body = DepthStream.body(in, head);
        DepthStream.Map a = DepthStream.readMap(body);
        assertEquals(11, a.unixMs);
        assertArrayEquals(java.util.Arrays.copyOfRange(one, DepthStream.HEADER_BYTES, one.length), a.data);
        assertEquals(2, DepthStream.readMap(body).seq);
        assertNull(DepthStream.readMap(body));
    }
}

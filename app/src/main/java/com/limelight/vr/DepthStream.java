package com.limelight.vr;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/**
 * AI 3D: the depth maps the VR Desktop Host app sends (docs/PROTOCOL.md, v3). The host estimates how far away each
 * part of the screen picture is; the eye shader shifts the picture sideways by that, in opposite directions for the
 * two eyes, so a flat picture gets depth. This class reads the stream: the HTTP response's head, then one
 * {@link Map} per record. Plain Java, so it can be checked without a phone.
 */
public final class DepthStream {
    public static final String PATH = "/vr/v3/depth";
    /** A record's first four bytes. */
    static final byte[] MAGIC = {'V', 'R', 'D', '3'};
    static final int HEADER_BYTES = 24;
    static final int MIN_WIDTH = 16, MIN_HEIGHT = 9, MAX_SIZE = 512;
    /** How far {@link #readMapResync} looks for the next record after a broken one: a few records' worth. */
    static final int MAX_RESYNC_BYTES = 4 * (HEADER_BYTES + MAX_SIZE * MAX_SIZE);
    /** The response's status line and headers end well before this. */
    private static final int MAX_HEAD_BYTES = 8 * 1024;

    /** One depth map: {@code data[y * width + x]}, rows from the top; 255 is nearest, 0 farthest. */
    public static final class Map {
        public final int width, height;
        public final long seq, unixMs;
        public final byte[] data;

        Map(int width, int height, long seq, long unixMs, byte[] data) {
            this.width = width;
            this.height = height;
            this.seq = seq;
            this.unixMs = unixMs;
            this.data = data;
        }
    }

    /** The head of the host's HTTP response: its status, and whether the body is in chunks. */
    static final class Head {
        final int status;
        final boolean chunked;

        Head(int status, boolean chunked) {
            this.status = status;
            this.chunked = chunked;
        }
    }

    private DepthStream() {
    }

    /**
     * Reads the status line and the headers, up to and including the empty line after them.
     *
     * @throws IOException if the stream ends first or this isn't an HTTP response
     */
    static Head readHead(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        while (sb.length() < 4 || !sb.substring(sb.length() - 4).equals("\r\n\r\n")) {
            int b = in.read();
            if (b < 0) {
                throw new EOFException("the response ended in its headers");
            }
            sb.append((char) b);
            if (sb.length() > MAX_HEAD_BYTES) {
                throw new IOException("the response's headers are too long");
            }
        }
        String head = sb.toString();
        String[] status = head.substring(0, head.indexOf("\r\n")).split(" ");
        if (!head.startsWith("HTTP/1.") || status.length < 2) {
            throw new IOException("not an HTTP response");
        }
        int code;
        try {
            code = Integer.parseInt(status[1]);
        } catch (NumberFormatException e) {
            throw new IOException("not an HTTP response");
        }
        boolean chunked = false;
        for (String line : head.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase("Transfer-Encoding") &&
                    line.substring(colon + 1).trim().equalsIgnoreCase("chunked")) {
                chunked = true;
            }
        }
        return new Head(code, chunked);
    }

    /** The body as the host wrote it: {@code in} itself, or its chunks joined when the response is chunked. */
    static InputStream body(InputStream in, Head head) {
        return head.chunked ? new ChunkedInput(in) : in;
    }

    /**
     * Reads one record; a record whose header is broken is skipped by looking for the next {@link #MAGIC}. A host
     * build of 16 Nov 2026 sent the odd record with its header overwritten by map data, every few seconds.
     *
     * @param skipped counts the bytes skipped, at index 0; may be null
     * @return the map, or null when the stream ended cleanly between two records
     * @throws IOException if the stream ends inside a record, or no record follows within {@link #MAX_RESYNC_BYTES}
     */
    static Map readMapResync(InputStream in, long[] skipped) throws IOException {
        byte[] header = new byte[HEADER_BYTES];
        int first = in.read();
        if (first < 0) {
            return null;
        }
        header[0] = (byte) first;
        readFully(in, header, 1, MAGIC.length - 1);
        long dropped = 0;
        while (!(header[0] == MAGIC[0] && header[1] == MAGIC[1] && header[2] == MAGIC[2] && header[3] == MAGIC[3])) {
            int next = in.read();
            if (next < 0) {
                throw new EOFException("the stream ended while looking for a depth record");
            }
            if (++dropped > MAX_RESYNC_BYTES) {
                throw new IOException("not a depth record");
            }
            System.arraycopy(header, 1, header, 0, MAGIC.length - 1);
            header[MAGIC.length - 1] = (byte) next;
        }
        if (skipped != null) {
            skipped[0] += dropped;
        }
        readFully(in, header, MAGIC.length, HEADER_BYTES - MAGIC.length);
        return parseRecord(in, header);
    }

    /**
     * Reads one record.
     *
     * @return the map, or null when the stream ended cleanly between two records
     * @throws IOException if the stream ends inside a record or the record isn't one
     */
    static Map readMap(InputStream in) throws IOException {
        byte[] header = new byte[HEADER_BYTES];
        int first = in.read();
        if (first < 0) {
            return null;
        }
        header[0] = (byte) first;
        readFully(in, header, 1, HEADER_BYTES - 1);
        for (int i = 0; i < MAGIC.length; i++) {
            if (header[i] != MAGIC[i]) {
                throw new IOException("not a depth record");
            }
        }
        return parseRecord(in, header);
    }

    /** The rest of a record whose 24-byte header has been read and starts with {@link #MAGIC}. */
    private static Map parseRecord(InputStream in, byte[] header) throws IOException {
        int width = (int) little(header, 4, 2), height = (int) little(header, 6, 2);
        long seq = little(header, 8, 4), unixMs = little(header, 12, 8), length = little(header, 20, 4);
        if (width < MIN_WIDTH || height < MIN_HEIGHT || width > MAX_SIZE || height > MAX_SIZE ||
                length != (long) width * height) {
            throw new IOException("a depth record of " + width + "x" + height + " with " + length + " bytes");
        }
        byte[] data = new byte[(int) length];
        readFully(in, data, 0, data.length);
        return new Map(width, height, seq, unixMs, data);
    }

    private static long little(byte[] b, int offset, int bytes) {
        long v = 0;
        for (int i = bytes - 1; i >= 0; i--) {
            v = (v << 8) | (b[offset + i] & 0xFF);
        }
        return v;
    }

    private static void readFully(InputStream in, byte[] b, int offset, int length) throws IOException {
        while (length > 0) {
            int n = in.read(b, offset, length);
            if (n < 0) {
                throw new EOFException("the stream ended inside a depth record");
            }
            offset += n;
            length -= n;
        }
    }

    /** HTTP/1.1 chunked transfer encoding, read as one stream. */
    private static final class ChunkedInput extends InputStream {
        private final InputStream in;
        private long left;
        private boolean ended;

        ChunkedInput(InputStream in) {
            this.in = in;
        }

        @Override
        public int read() throws IOException {
            byte[] one = new byte[1];
            return read(one, 0, 1) < 0 ? -1 : one[0] & 0xFF;
        }

        @Override
        public int read(byte[] b, int offset, int length) throws IOException {
            if (ended) {
                return -1;
            }
            if (left == 0) {
                String size = line();
                if (size.isEmpty()) {
                    // The line break that ends the chunk before
                    size = line();
                }
                int extension = size.indexOf(';');
                try {
                    left = Long.parseLong((extension >= 0 ? size.substring(0, extension) : size).trim(), 16);
                } catch (NumberFormatException e) {
                    throw new IOException("a chunk without a size");
                }
                if (left == 0) {
                    ended = true;
                    return -1;
                }
            }
            int n = in.read(b, offset, (int) Math.min(length, left));
            if (n < 0) {
                throw new EOFException("the stream ended inside a chunk");
            }
            left -= n;
            return n;
        }

        private String line() throws IOException {
            StringBuilder sb = new StringBuilder();
            for (int c; (c = in.read()) != '\n'; ) {
                if (c < 0) {
                    if (sb.length() == 0) {
                        ended = true;
                        return "0";
                    }
                    throw new EOFException("the stream ended inside a chunk's size");
                }
                if (c != '\r') {
                    sb.append((char) c);
                }
                if (sb.length() > 32) {
                    throw new IOException("a chunk without a size");
                }
            }
            return sb.toString();
        }
    }
}

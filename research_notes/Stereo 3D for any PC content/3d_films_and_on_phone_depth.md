# Real 3D films on a Windows PC as half SBS/TB, and on-phone 2D-to-3D by depth estimation (state: November 2026)

Reading notes. Each finding is tagged: **[measured]** = a number someone measured and published, **[vendor]** = a maker's own claim or documentation, **[anecdote]** = a forum or user report, **[doc]** = project or reference documentation. "(extract)" means I saw the statement only in a search-result extract and could not open the page itself. Prose from sources is paraphrased; option and menu names are given as written in the source. Five sites returned HTTP 403 to a normal fetch and were skipped, as instructed: forum.kodi.tv, kodi.wiki, androidauthority.com, hothardware.com and support.leiainc.com. No bot-protection workaround was used.

---

## 1. Which 3D film formats exist in practice, and which are easy to obtain legally?

### Takeaway
The only full-quality packaged format is 3D Blu-ray (H.264 MVC, 1080p at 24 fps per eye), and discs are still released in 2026. Streaming 3D (MV-HEVC) is sold only inside headset ecosystems (Apple Vision Pro), so for a Windows PC the lawful sources are 3D Blu-ray discs and freely licensed stereoscopic films.

### Cited Findings
- **[doc]** Full-resolution 3D Blu-ray output is "frame packing": one 1920x2205 frame at 24 Hz holding both 1080p views; the r/htpc 3D wiki (draft, last updated 2026-10-10) calls this the only way to get full HD 3D per eye on a 1080p 3D display, because half SBS/OU at 1080p loses per-eye resolution — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)
- **[doc]** A 3D film can be stored with MVC and sent to a TV as HDMI frame packing; MVC is the compression on the disc, frame packing is the HDMI transport — [Emby Learn, frame packing](https://emby.media/learn/articles/video/stereoscopic-spatial/frame-packing-layouts/Video-3D-Frame-Packing.html) (extract)
- **[doc]** In MVC the base stream is ordinary AVC (one eye) and the second stream is a difference layer for the other eye, as described on the FFmpeg user list (November 2023) — [FFmpeg-user](https://ffmpeg.org/pipermail/ffmpeg-user/2023-November/057234.html) (extract)
- **[doc]** Half SBS: a 1920x1080 frame holds two 960x1080 views (2,073,600 luma samples in total). Full SBS: a 3840x1080 frame holds two 1920x1080 views (4,147,200 samples). Each half-SBS region is stored at 8:9 and must be widened by two for display — [Emby Learn, side by side](https://emby.media/learn/articles/video/stereoscopic-spatial/frame-packing-layouts/Video-3D-Side-By-Side.html)
- **[doc]** Left-first storage is Matroska StereoMode 1 and right-first is StereoMode 11; swapping the regions reverses the sign of the disparity (depth inverts) — [Emby Learn, side by side](https://emby.media/learn/articles/video/stereoscopic-spatial/frame-packing-layouts/Video-3D-Side-By-Side.html)
- **[doc]** 3D Blu-ray is still being issued: Avatar: Fire and Ash came out on Blu-ray 3D (two discs) on 19 May 2026 — [High Def Digest](https://bluray.highdefdigest.com/156410/avatarfireandash3d.html), [Cultsploitation listing](https://cultsploitation.com/release/avatar-fire-and-ash-3d-blu-ray/) (extracts). German releases from Universal/DreamWorks (Fast & Furious 10, The Super Mario Bros. Movie, Jurassic World: Rebirth and others) are also listed — [areadvd.de](https://www.areadvd.de/news/fast-furious-10-und-weitere-blu-ray-3d-neuheiten-mit-dolby-atmos/) (extract). One reviewer expects few further 3D discs in the US market (opinion) — [High Def Digest](https://bluray.highdefdigest.com/156410/avatarfireandash3d.html) (extract)
- **[vendor]** Apple sells and rents 3D films in the Apple TV app on Vision Pro (a "3D movies" section); earlier purchases with a 3D version show a 3D badge — [Apple Vision Pro User Guide](https://support.apple.com/guide/apple-vision-pro/tanc09caabb3/visionOS), [Apple support 119936](https://support.apple.com/en-qa/119936) (extracts). Recent titles (Avatar: Fire and Ash, The Super Mario Galaxy Movie) were announced in 3D for Vision Pro — [Road to VR](https://roadtovr.com/avatar-fire-ash-super-mario-galaxy-movie-3d-release-vision-pro/) (extract)
- **[doc]** Disney+ on Quest has no 3D films, unlike its Vision Pro app — [Road to VR](https://www.roadtovr.com/?p=126087) (extract). One September 2026 comparison says Galaxy XR sells and rents 3D films in Google TV (single secondary source, unverified) — [virtual.reality.news](https://virtual.reality.news/news/xreal-vs-apple-vision-pro-for-3d-movies-what-each-plays/) (extract)
- **[doc]** MV-HEVC (the codec of Apple's stereo "spatial" video): FFmpeg gained MV-HEVC decoding in the 7.1 cycle (patches August to September 2024), 10-bit MV-HEVC decoding was reported correct against the reference decoder in February 2025, and NVENC MV-HEVC encoding (two views) was added in July 2025 — [FFmpeg-devel RFC/PATCH](https://ffmpeg.org/pipermail/ffmpeg-devel/2024-August/332693.html), [FOSDEM 2025 talk](https://fosdem.org/schedule/event/fosdem-2025-6023-multiview-decoding-in-libavcodec-and-ffmpeg-cli), [FFmpeg-devel 10-bit](https://ffmpeg.org/pipermail/ffmpeg-devel/2025-February/339635.html), [FFmpeg-cvslog NVENC](https://ffmpeg.org/pipermail/ffmpeg-cvslog/2025-July/149136.html) (extracts)
- **[doc]** A free, lawful stereoscopic film exists: the 2013 Big Buck Bunny re-render in 4K, 60 fps and stereo 3D (Creative Commons Attribution 3.0), hosted at download.blender.org/demo/movies/BBB/; the stereo files are top-and-bottom with the left eye on top, plus anaglyph versions — [peach.blender.org](https://peach.blender.org/2013/12/high-frame-rate-4k-and-stereo-3d-release/), [archived download guide (2021 copy)](https://webcf.waybackmachine.org/web/20210814085935/http://bbb3d.renderfarming.net/download.html) (extracts)
- **[doc]** The Kodi wiki's samples page includes a 3D MVC MKV test file (referred to in a CoreELEC thread), useful as a lawful MVC test clip — [CoreELEC forum](https://discourse.coreelec.org/t/3d-frame-packed-mvc-output-with-coreelec/9395?page=30) (extract)

### Inferences
- For a Windows PC the practical lawful route to studio 3D films is the 3D Blu-ray disc. Apple's and Disney's 3D streams are DRM-bound to the headset and cannot be shown on a Windows desktop for streaming to the phone.
- Half/full SBS and TB files of studio films are not sold as such; they are produced from a disc. Anaglyph is irrelevant here because the viewer gives each eye its own image.
- Big Buck Bunny 3D (top-and-bottom, 60 fps) is a good free test clip for the app's TB mode and for cadence tests, because it is not 24 fps.

### Gaps
- I did not research the legal status of decrypting one's own 3D Blu-ray discs; it differs by country and should be checked before recommending any disc-to-file workflow. The SVP forum only notes that unlicensed players need decryption software for physical discs ([SVP forum](https://www.svp-team.com/forum/viewtopic.php?id=4163)).
- No official count of 3D titles on Apple TV or Disney+ was found.
- The Blender download links come from old pages (2013 and a 2021 archive); not verified live.

---

## 2. Which Windows players output half SBS or half TB fullscreen from each format? Which decode MVC 3D Blu-ray and convert on the fly?

### Takeaway
Two free players decode MVC and repack it live: MPC-BE (built-in MVC decoder, over-under output only) and PotPlayer (built-in MVC decoder, SBS or TAB at half or full resolution, but newer builds are broken and the author plans to remove 3D). mpv and VLC cannot decode MVC (FFmpeg limitation) but can repack existing SBS/TB files; PowerDVD dropped 3D after version 19.

### Cited Findings
**MPC-BE**
- **[doc]** MPC-BE settings for 3D Blu-ray (original how-to, September 2017): Options > Internal filters > Video decoders > tick "H264 (MVC 3D)"; View > Stereo 3D mode > "Half OverUnder" or "OverUnder". Intel Media SDK DLLs must be installed. Build 1.5.3.4455 was confirmed working in March 2019 — [SVP forum thread](https://www.svp-team.com/forum/viewtopic.php?id=4163)
- **[doc]** The r/htpc wiki says current MPC-BE decodes 3D Blu-ray natively with its MVC decoder option, so madVR and LAV are not needed; steps given: Stereo 3D > OverUnder, Video Frame "Stretch to Window", then fullscreen — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)
- **[anecdote]** A user reported in July 2025 that MPC-BE supports neither side-by-side nor frame-sequential output (over-under only), and that it felt more jittery than PotPlayer on his system — [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)

**PotPlayer**
- **[doc]** PotPlayer: Preferences > 3D Mode > tick "Enable H.264 MVC 3D Decoder" (needs Intel Media SDK DLLs for 3D Blu-ray) — [SVP wiki, PotPlayer](https://www.svp-team.com/wiki/SVP:Daum_PotPlayer) (extract). Then Video > 3D Video Mode > "MVC 3D Output Mode" (labelled "MVC 3D Transfer Mode" in 2025 posts) > a "Synthesized View", either SBS/TAB at half resolution or at full resolution; "TAB at full resolution" is suggested for a 4K TV — [SVP forum thread](https://www.svp-team.com/forum/viewtopic.php?id=4163), [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)
- **[anecdote]** The Intel Media SDK MVC decoder does not need an Intel CPU; the SVP developer runs it on an AMD system with an Nvidia card (July 2025) — [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)
- **[anecdote]** Version problems: PotPlayer build 240509 and later broke 3D SBS layout detection (the SBS view looks quadrupled); a helper script therefore installs build 240315; for use with SVP the last working build is 220706 — [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)
- **[anecdote]** The PotPlayer developer, as relayed by a forum user on 16 July 2025, said the 3D playback feature is no longer developed and will be removed in the near future — [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)
- **[anecdote]** The r/htpc wiki's AMD guide found PotPlayer's MVC decoding slow on AMD hardware without the Intel hardware decoding plugin — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

**LAV Filters + madVR (with MPC-HC, MPC-BE or PotPlayer as the shell)**
- **[doc]** LAV Filters 0.68 added H.264 MVC 3D demuxing (MKV 3D, Blu-ray discs, SSIF) and MVC 3D decoding, which requires madVR 0.90 or newer; version 0.77 re-enabled experimental Intel GPU acceleration for MVC, off by default — [LAV Filters changelog at codecguide](https://codecguide.com/changelogs_lavfilters.htm) (extract)
- **[doc]** madVR does the 3D rendering; where frame-packed output is unavailable it offers side-by-side and top-and-bottom output — [JRiver forum, MC21 3D thread](https://yabb.jriver.com/interact/index.php/topic,103931.msg722471.html) (extract)
- **[doc]** madVR settings: Rendering > Stereo 3D > enable stereo 3D playback, plus automatic fullscreen exclusive and switching to a matching display mode at playback start. MPC-HC or PotPlayer + madVR + top-bottom is listed as a working Windows 11 combination — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

**Stereoscopic Player (3dtv.at, paid with trial)**
- **[vendor]** Inputs include 3D Blu-ray files (*.ssif), Matroska, MP4, and stereo layouts side by side, over/under, frame-sequential, interlaced, 2D+depth. Outputs include side by side, over/under (also "for 3D-TVs" variants), row/column interlaced, anaglyph, dual screen — [3dtv.at feature list](https://www.3dtv.at/Products/Player/Features_en.aspx)
- **[anecdote]** r/htpc calls it the easiest player; it needs 32-bit LAV Filters, H.265 MKV files must be renamed .mp4, Blu-ray ISOs do not open directly but SSIF files do — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

**mpv, VLC, Bino (FFmpeg-based)**
- **[doc]** FFmpeg does not decode MVC (stated on the user list in July 2020 and again November 2023; a ticket exists) — [FFmpeg-user 2020](https://ffmpeg.org/pipermail/ffmpeg-user/2020-July/049257.html), [FFmpeg-user 2023](https://ffmpeg.org/pipermail/ffmpeg-user/2023-November/057225.html) (extracts). The SVP developer stated in June 2018 that mpv does not support MVC — [SVP forum thread](https://www.svp-team.com/forum/viewtopic.php?id=4163)
- **[doc]** FFmpeg's stereo3d filter converts between packed layouts; its modes include sbsl (side by side, left first), sbs2l (half-width side by side), abl and ab2l (above-below, full and half height) — [FFmpeg stereo3d source, 7.1](https://ffmpeg.org/doxygen/7.1/vf__stereo3d_8c_source.html) (extract)
- **[vendor]** Bino is a free 3D/VR video player (stereoscopic input in various formats, 180/360 video, SteamVR) — [bino3d.org](https://bino3d.org/). **[anecdote]** On Windows only the old 1.6.x works and it has a bug with H.265 SBS files; 2.x was Linux-only in r/htpc's tests — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

**Kodi**
- **[anecdote]** A 2021 Kodi forum thread covers Kodi-native 3D MVC playback on Windows for Intel HTPCs/NUCs (v19+), with a caveat that starting Kodi while Windows is in 3D display mode breaks rendering; an older reply says Kodi's internal player does not support MVC — [Kodi forum thread 365120](https://forum.kodi.tv/showthread.php?tid=365120), [Kodi forum thread 229692](https://forum.kodi.tv/showthread.php?tid=229692) (extracts only; the site blocked direct reading)
- **[anecdote]** Plex forum users name Kodi and JRiver as players that handle 3D MVC MKV directly — [Plex forum](https://forums.plex.tv/t/3d-mvc-mkv-support/160180.md) (extract)

**PowerDVD, DVDFab, Leawo, sView**
- **[vendor]** CyberLink removed 3D (including Blu-ray 3D) from PowerDVD versions released after April 2020; Blu-ray 3D was added in version 10 and removed in 20 — [CyberLink forum quoting the FAQ](https://forum.cyberlink.com/forum/posts/list/82558.page), [Wikipedia: PowerDVD](https://en.wikipedia.org/wiki/PowerDVD) (extracts). r/htpc: PowerDVD 19 only switches 3D on when the connected display officially supports frame packing — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)
- **[vendor]** DVDFab Player plays 3D Blu-ray discs, ISOs and folders and SBS/top-bottom files; its four listed 3D output modes are anaglyph red/cyan, checkerboard, row-interleaved and HDMI 1.4 3D TV, with no side-by-side output listed — [VideoHelp listing](https://www.videohelp.com/software/DVDFab-Media-Player), [PR Newswire, DVDFab Player 5](https://prnewswire.com/news-releases/fengtao-software-brings-3d-playback-support-to-its-dvdfab-player-5-300641041.html) (extracts)
- **[doc]** sView (free) offers a "Top-and-Bottom [HDMI]" layout only when a 1920x2205 display is detected, decodes audio to PCM, and plays SSIF files in 2D only — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

### Inferences
- For this setup the app accepts half TB, so MPC-BE's over-under output is enough: MVC disc image or MKV 3D in, "OverUnder" or "Half OverUnder" out, video frame stretched to the 3840x2160 window. Each eye then gets 3840x1080 on the desktop, which holds every pixel of the 1920x1080 source view.
- For half SBS at 4K, PotPlayer's "SBS at full resolution" synthesized view (3840x1080) stretched to the 16:9 screen gives 1920x2160 per eye, again holding the full source. PotPlayer is the riskier choice: pin a build of 240315 or older and expect the feature to disappear.
- mpv/VLC/Bino are fine for files that are already SBS/TB (and mpv can turn full SBS into half SBS or TB with the lavfi stereo3d filter), but they show only the 2D base view of an MVC source.
- DVDFab's listed outputs target 3D TVs and anaglyph, so it is unlikely to give a plain half SBS desktop picture.

### Gaps
- Kodi's current (v21/v22) MVC status on Windows with Nvidia GPUs is unconfirmed: forum.kodi.tv and kodi.wiki returned 403 and were skipped.
- No official PotPlayer or MPC-BE documentation of the 3D options was found; everything comes from the SVP forum and the r/htpc wiki.
- Swap-eyes and parallax/convergence shift controls in each player were not documented in the sources I could read. Leawo's 3D output modes are unclear (only affiliate review pages found, e.g. [Vidmore review](https://vidmore.com/?p=29912)).
- Whether any current Windows player decodes MV-HEVC to SBS live was not found; FFmpeg 7.1+ can decode it, so mpv builds on recent FFmpeg may, untested.

---

## 3. Does half SBS at 3840x2160 (1,920 columns per eye) keep full quality when the display shows about 1,300 columns per eye? Half vs full SBS quality

### Takeaway
Yes. A 4K half-SBS (or half-TB) desktop frame carries the full 1920x1080 per eye of a 3D Blu-ray, and 1,920 stored columns exceed the roughly 1,290 the phone can show. "Half SBS is worse" in the sources refers to 1080p-wide frames, where each eye has only 960 columns.

### Cited Findings
- **[doc]** In a 1920x1080 half-SBS frame each eye's detail comes from 960 stored columns even after widening; full SBS (3840x1080) stores 1920 columns per eye — [Emby Learn, side by side](https://emby.media/learn/articles/video/stereoscopic-spatial/frame-packing-layouts/Video-3D-Side-By-Side.html)
- **[anecdote]** A VideoHelp poster describes the step from 960 to 1920 columns per eye (half to full SBS at 1080p) as a large visible improvement; another notes that half SBS in a 4K frame gives true 1920x1080 per eye — [VideoHelp thread](https://forum.videohelp.com/showthread.php?p=2633088), [VideoHelp thread](https://forum.videohelp.com/showthread.php?p=2320394) (extracts; which post is in which thread not verified)
- **[anecdote]** A Bigscreen user: to see full-SBS quality the desktop must run at 3840x2160; otherwise viewers get half-SBS quality — [Steam, Bigscreen discussion](https://steamcommunity.com/app/457550/discussions/0/1742232339931847185) (extract)
- **[doc]** iw3 writes full SBS by default and offers --half-sbs for older VR devices; its desktop streaming mode defaults to half SBS because the Meta Quest browser only supports that — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md), [iw3 desktop doc](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- **[doc]** The 3D Blu-ray source is 1920x1080 per eye (frame-packed 1920x2205) — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d)

### Inferences
- Horizontal budget: source 1,920 columns per eye, 4K half-SBS stream 1,920 columns per eye, phone about 1,290 columns per eye. The phone display is the limit, so nothing is lost by half SBS at 4K; full SBS (7680x2160) would add nothing visible.
- What must be avoided is a 1080p half-SBS file or a player set to "SBS at half resolution" (1920x1080 total): 960 columns per eye is below the 1,290 the phone shows and would look soft.
- Half TB at 4K gives 3840x1080 per eye: 1,080 rows equal the source rows, so it is equally lossless for a Blu-ray source.
- The stream is HEVC 4:2:0, so colour detail is half the luma resolution: about 960 colour columns per eye in half SBS, or 540 colour rows per eye in half TB. For 16:9 film in a 1,290-column eye window (about 725 rows), half SBS keeps full vertical colour and slightly less than display-resolution horizontal colour; half TB is the reverse. The difference should be small; no source tested it.

### Gaps
- No controlled test comparing half SBS and half TB through a 4:2:0 video stream on a low-resolution-per-eye headset was found; the chroma reasoning above is arithmetic, not a measurement.

---

## 4. Frame cadence: 24 fps films and the display refresh rate, also in VR players

### Takeaway
Sources agree that each film frame should be held for a whole, equal number of refreshes: 24 fps on 60 Hz alternates 50 ms and 33.3 ms holds (judder), while 48/72/96/120 Hz hold every frame equally. For 23.976 fps material the refresh must also be the /1.001 variant, or a frame is repeated about every 42 seconds.

### Cited Findings
- **[doc]** 24 fps on 60 Hz needs a repeat pattern alternating three and two refreshes, giving holds of 50 ms and 33.333 ms against the intended 41.667 ms; at 120 Hz each frame gets exactly five refreshes; this removes the uneven repeats but not the 24 fps motion sampling itself — [Emby Learn, frame-rate matching](https://emby.media/learn/articles/display-av/motion/refresh-synchronization/Display-Frame-Rate-Matching.html)
- **[doc]** 24000/1001 fps material on an exact 24.000 Hz grid drifts by one full refresh interval (41.667 ms) every 1,000 frames, forcing a repeat or drop; using 24000/1001 Hz or 120000/1001 Hz removes it; menu labels "24" and "120" may be rounded — [Emby Learn, frame-rate matching](https://emby.media/learn/articles/display-av/motion/refresh-synchronization/Display-Frame-Rate-Matching.html)
- **[anecdote]** Blur Busters forum posters recommend that a player match at least a double or triple multiple of the source rate, listing 24, 48 and 72 Hz for film — [Blur Busters forum](https://forums.blurbusters.com/viewtopic.php?p=2151), [Blur Busters forum](https://forums.blurbusters.com/viewtopic.php?p=120755) (extracts)
- **[vendor]** Meta: 60 Hz on Quest is reserved for media player apps, to synchronise 30 or 60 fps video; media apps may use higher rates. Quest 3 supports 72, 80, 90, 96, 100 and 120 Hz; Quest 2 supports 72, 80, 90, 120 Hz (96/100 display-dependent). The page gives no 24 fps guidance — [Meta developer docs, display refresh rate](https://developers.meta.com/horizon/documentation/native/android/mobile-display-refresh-rate/)
- **[anecdote]** A Vision Pro (M5) user reports uneven motion in slow pans for 24p/25p files in Infuse because the headset stays at 90 Hz, which is not a multiple of either rate (single report) — [Firecore community](https://community.firecore.com/t/24-25p-playback-judder-on-m5-vision-pro-due-to-90-hz-frame-rate-matching-issue/60315) (extract)
- **[anecdote]** For 3D Blu-ray on a Quest, a user judged Virtual Desktop + SVP + MPC-BE best when refresh rates were matched (June 2025). With RIFE interpolation on an RTX 3060 (external), 24 to 48 fps at 1920x1080 was stable and 24 to 60 stuttered — [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)
- **[doc]** madVR should have 1080p23 and 1080p24 listed as display modes and switch to the matching mode at playback start; Windows "3D mode" sets a frame-packed 24 Hz mode — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d), [SVP forum, 2025 posts](https://www.svp-team.com/forum/viewtopic.php?pid=87054)

### Inferences
- In this setup a 24 fps film played on a 60 Hz desktop and streamed at 60 fps has the 3:2 pattern baked into the stream; the phone cannot undo it. From 1,000 frames at 23.976 fps, the /1.001 mismatch alone would add one repeat about every 41.7 seconds.
- Even options, in order of cost on the phone: (a) run the host display and the stream at 48 fps (two refreshes per frame) or 72 fps (three), if the stream path and the phone panel accept that rate; (b) 120 fps, five refreshes per frame, but 4K120 decode is probably beyond a phone already heat-limited at 4K60; (c) keep 60 fps and interpolate 24 to 60 on the PC (SVP-type), accepting interpolation artifacts.
- A 48 fps stream also cuts decode and render work by 20% against 60 fps, which helps the heat limit.
- Quest rates of 72, 96 and 120 Hz are whole multiples of 24; 80, 90 and 100 are not (arithmetic on Meta's list).

### Gaps
- Whether Sunshine/Moonlight and the Galaxy S22 Ultra panel accept 48 or 72 fps (and the 47.952/71.928 variants) was not researched here.
- No VR player documentation (Skybox, 4XVR, DeoVR) stating its 24 fps handling was found; the Meta page is silent on 24 fps.

---

## 5. Offline AI 2D-to-3D conversion of films (iw3/nunif, Owl3D, others)

### Takeaway
Offline converters give convincing depth but not the quality of a film shot or professionally converted in 3D: sources describe edge artifacts and flat foregrounds. Speed reports range from several frames per second to many hours per film; iw3 is free, Owl3D is paid.

### Cited Findings
- **[doc]** iw3 converts 2D images and video to SBS for VR: a depth model produces a depth map, then a lightweight grid-sample-based model makes the stereo pair. Depth models supported: ZoeDepth, Depth Anything V1/V2, Depth Pro, Distill Any Depth, Video Depth Anything, Depth Anything 3 — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- **[doc]** iw3 outputs full SBS by default; options --half-sbs, --tb, --half-tb, --anaglyph, --cross-eyed; divergence default 2.0 (higher brings the scene closer but shows more artifacts); convergence default 0.5; frame rate capped at 30 fps unless --max-fps is raised; 60 fps takes twice as long as 30 — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- **[doc]** Quality limits named by the iw3 author: Depth Anything is accurate but causes artifacts at foreground/background edges (an edge-dilation option, default 2, reduces them); foregrounds can look flat, especially outdoors — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- **[doc]** Hardware named in the README without speeds: RTX 3070 Ti 8 GB and GTX 1050 Ti 4 GB both work with default options. hevc_nvenc is limited to 8192 pixels wide and h264_nvenc to 4096 — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- **[anecdote]** iw3 speed: about 9 fps at 1080p and 4 fps at 4K on a laptop RTX 3070 8 GB with the low-VRAM option; another user calls it reasonably fast on an RTX 3080 12 GB, depending on depth resolution — [Reddit r/Xreal thread, April 2025](https://www.reddit.com/r/Xreal/comments/1jv0mpi/converting_2d_video_to_3d_video/) (extract, read through a search result)
- **[anecdote]** Owl3D prices reported by users: a US$139 lifetime licence and about US$10 per month — [Blu-ray.com forum](https://forum.blu-ray.com/showthread.php?p=21903767), [Trustpilot](https://www.trustpilot.com/review/owl3d.com) (extracts; no official price list read)
- **[anecdote]** Owl3D speed reported by users: a two-hour film took 4.5 hours at Full HD and 10.5 hours at 4K for one user; another estimated 48 hours on an average computer. **[vendor]** The developers say most users can process a two-hour film overnight at default settings — [Trustpilot](https://www.trustpilot.com/review/owl3d.com) (extracts)
- **[anecdote]** A 2024 comparison rated Owl3D ahead of Spatial Media Toolkit on quality and behind on speed; one user says the result does not match footage from his 3D camera — [ProVideo Coalition](https://www.provideocoalition.com/3d-stereoscopic-video-fake-it-or-make-it/amp/), [Trustpilot](https://www.trustpilot.com/review/owl3d.com) (extracts)
- **[doc]** Other tools that exist: VisionDepth3D (open-source depth-driven film conversion) — [VisionDepth3D](https://visiondepth.github.io/VisionDepth3D/); Tencent StereoCrafter (open model, discussed January 2025) — [Reddit r/StableDiffusion](https://www.reddit.com/r/StableDiffusion/comments/1hwbexb/stereocrafter_an_open_model_by_tencent/) (extracts; neither evaluated)

### Inferences
- From the anecdotal figures, a two-hour 24 fps film (about 173,000 frames) at 9 fps takes roughly 5.3 hours; that is the same order as Owl3D's reported 4.5 hours at Full HD. An RTX 2070 is in a similar class to those laptop cards, so "overnight per film" is a fair planning figure, unverified.
- Converted 3D remains an estimate of depth; real 3D Blu-ray is preferable whenever the title exists in 3D.

### Gaps
- No controlled quality comparison between AI-converted and native 3D versions of the same film was found.
- No official iw3 throughput benchmark exists in its README; no RTX 2070 figure was found. Owl3D's current official pricing page was not read.

---

## 6. Published inference times of monocular depth models on Snapdragon 8 Gen 1; is 60 or 30 fps realistic?

### Takeaway
On Qualcomm's own tables, Depth Anything V2 Small at 518x518 takes 66 to 72 ms per frame on the Snapdragon 8 Gen 1 NPU in float (about 14 to 15 fps) and 33.5 ms quantized (about 30 fps), model only. MiDaS-small at 256x256 takes 1.5 to 5.3 ms. So 60 fps is realistic only with a small, low-resolution model; 30 fps with Depth Anything V2 is borderline and assumes nothing else loads the chip.

### Cited Findings
All rows below are vendor-published profiling results (Qualcomm AI Hub Models, QAIRT 2.50, ONNX Runtime 1.30.0), NPU as compute unit, model inference only.

| Model (checkpoint) | Input | Params | Runtime, precision | Snapdragon 8 Gen 1 time | Rate (computed) |
|---|---|---|---|---|---|
| Depth Anything V2 (Small) | 518x518 | 24.7 M | QNN_DLC, float | 66.405 ms | 15.1 fps |
| Depth Anything V2 (Small) | 518x518 | 24.7 M | TFLite, float | 67.65 ms | 14.8 fps |
| Depth Anything V2 (Small) | 518x518 | 24.7 M | ONNX, float | 71.72 ms | 13.9 fps |
| Depth Anything V2 (Small) | 518x518 | 24.7 M | ONNX, w8a16 | 33.528 ms | 29.8 fps |
| Depth Anything V3 (da3-small) | 518x518 | 24.7 M | ONNX, float | 89.007 ms | 11.2 fps |
| Depth Anything V3 (da3-small) | 518x518 | 24.7 M | QNN_DLC, float | 98.896 ms | 10.1 fps |
| Depth Anything V3 (da3-small) | 518x518 | 24.7 M | TFLite, float | 105.576 ms | 9.5 fps |
| MiDaS v2 (MiDaS_small) | 256x256 | 16.6 M | TFLite, w8a8 | 1.485 ms | 673 /s |
| MiDaS v2 (MiDaS_small) | 256x256 | 16.6 M | QNN_DLC, w8a8 | 1.736 ms | 576 /s |
| MiDaS v2 (MiDaS_small) | 256x256 | 16.6 M | ONNX, float | 4.379 ms | 228 /s |
| MiDaS v2 (MiDaS_small) | 256x256 | 16.6 M | TFLite, float | 5.288 ms | 189 /s |

- **[vendor, measured by the vendor]** Depth Anything V2 rows, peak memory up to about 470 to 515 MB, model file 94.3 MB (float) — [Qualcomm Depth-Anything-V2 model card](https://huggingface.co/qualcomm/Depth-Anything-V2)
- **[vendor, measured by the vendor]** Depth Anything V3 rows — [Qualcomm Depth-Anything-V3 model card](https://huggingface.co/qualcomm/Depth-Anything-V3)
- **[vendor, measured by the vendor]** MiDaS rows; model size 63.2 MB float, 16.9 MB w8a8; quantized is 2.5 to 3.5 times faster than float — [Qualcomm Midas-V2 model card](https://huggingface.co/qualcomm/Midas-V2)
- **[vendor]** Newer chips for scale, Depth Anything V2 Small float at 518x518: Snapdragon 8 Gen 3 about 30.7 ms (TFLite/QNN), 8 Elite 21.5 ms, 8 Elite Gen 5 16.7 ms; w8a16 on 8 Elite Gen 5 11.9 ms — [Qualcomm Depth-Anything-V2 model card](https://huggingface.co/qualcomm/Depth-Anything-V2)
- **[vendor]** The numbers move with the toolchain: an older copy of the same card listed Snapdragon 8 Gen 1 at 85.8 ms (ONNX), 92.6 ms (QNN_DLC) and 92.7 ms (TFLite) — [mirror of an earlier card](https://hf-mirror.492719920.workers.dev/qualcomm/Depth-Anything-V2) (extract). Individual AI Hub profile jobs for the float model showed 84.0 ms on a Galaxy S23, 62.0 ms (August 2025) and 110 ms (June 2025) on a Galaxy S24, 46.9 ms on a Galaxy S25, and 191 ms then 119 ms on a QCS8450 proxy device — [AI Hub job](https://aihub.qualcomm.com/jobs/jgnmnk6mp), [AI Hub job](https://aihub.qualcomm.com/jobs/jgje2m715), [AI Hub job](https://aihub.qualcomm.com/jobs/jpvr6xwk5), [AI Hub job](https://aihub.qualcomm.com/jobs/jg94zl8q5) (extracts; mapping of job to device not verified)
- **[vendor]** Apple's Core ML Depth Anything V2 Small (FP16) lists 31.10 ms on iPhone 12 Pro Max and 33.90 ms on iPhone 15 Pro Max on the Neural Engine — [Apple Core ML model card](https://huggingface.co/apple/coreml-depth-anything-v2-small) (extract)
- **[vendor]** Google's LiteRT Qualcomm accelerator (24 November 2025): NPU up to 100 times faster than CPU and 10 times faster than GPU; 64 of 72 test models fully delegate to the NPU; measured on Snapdragon 8 Elite Gen 5; no Snapdragon 8 Gen 1 data and no power figures — [Google Developers Blog](https://developers.googleblog.com/en/unlocking-peak-performance-on-qualcomm-npu-with-litert/)
- **[doc]** An open Android demo runs Depth Anything V1/V2 Small through ONNX Runtime with 256- and 512-pixel V2 models (repo refreshed September 2026); it publishes no timings — [shubham0204/Depth-Anything-Android](https://github.com/shubham0204/Depth-Anything-Android)

### Inferences
- Frame budgets are 16.7 ms at 60 fps and 33.3 ms at 30 fps. Depth Anything V2 Small at 518x518 misses 60 fps by a factor of two (quantized) to four (float) on this chip, and only just meets 30 fps quantized with zero margin for pre- and post-processing.
- In Qualcomm's table the Snapdragon 8 Gen 1 values are identical to the QCS8450 rows, which suggests they were taken on that reference device, not on a Galaxy S22 Ultra; a phone under thermal load will be slower.
- Lowering the input size is the obvious lever: a transformer's cost falls at least in proportion to pixel count, so 364x364 would be roughly half the time (about 33 ms float, 17 ms quantized) and 266x266 about a quarter (about 17 ms float, 9 ms quantized). These are estimates; no published 8 Gen 1 figures at reduced input were found.
- Depth need not run at video rate: estimating every second or fourth frame and reusing the map between is a common trade (Passthrough+, question 8, upsamples depth in time), at the cost of depth lagging behind motion.
- MiDaS-small is fast enough for 60 fps with wide margin, but it is an older, coarser model at 256x256; expect clearly weaker object edges than Depth Anything.

### Gaps
- No GPU-delegate (Adreno 730) or NNAPI timings for these models were found; every published row is NPU.
- No published timing for Depth Anything V2 Small in w8a16 through QNN_DLC or TFLite on Snapdragon 8 Gen 1 (only the ONNX row exists), and none at input sizes below 518.
- The model cards do not report accuracy loss from quantization, power draw, or behaviour under concurrent GPU/decoder load.

---

## 7. Existing Android apps and open-source projects that do real-time 2D-to-3D on the phone

### Takeaway
On-phone real-time conversion exists as a product feature (VITURE SpaceWalker "Immersive 3D", XPlayer2 "Lazy 3D"), aimed at AR glasses and run on the NPU, but no maker publishes frame rate, resolution or heat figures, and VITURE recommends phones newer than the Galaxy S22 generation.

### Cited Findings
- **[vendor]** XPlayer2 (Android and iOS, free, for XREAL/Rokid/VITURE/RayNeo glasses): "Lazy 3D" runs a neural depth model on the device per frame and warps it into a stereo pair in real time, accelerated by the NPU on Android and the Neural Engine on iPhone; no model name, frame rate, resolution or device list is given; claims of low battery use and low heat are unmeasured. Its "PC Link" mode moves the depth work to a Windows/macOS PC so that the phone stays cool — [XPlayer2 site](https://xplayer2-landing.pages.dev/)
- **[vendor]** VITURE SpaceWalker Immersive 3D on Android: needs app 1.5.0+, Android 14+, a USB-C phone with DisplayPort output; recommends Galaxy S23 or newer; not supported on Exynos Samsung phones or Pixel 8/9; works for local video, photos and detected browser videos (screen conversion is iOS-only for now); warns that it may raise battery use significantly; no frame-rate, resolution or heat data — [VITURE Academy, Immersive 3D Android](https://www.viture.com/academy/xr_glasses/immersive_3d_android)
- **[vendor]** VITURE's marketing claims 2D-to-3D conversion in 30 milliseconds (unverified) — [VITURE blog](https://viture.com/blog/a-worlds-first-turn-2d-into-magical-3d-in-real-time) (extract)
- **[anecdote]** A reviewer of VITURE's glasses calls the effect playful and not a restoration of real depth, and an owner found it less natural than cinema 3D — [review page](https://yespress.io/products/viture-luma-ultra-xr-glasses) (extract)
- **[doc]** DepthMaker (Android, by the author of 3DSteroid) uses Depth-Anything-V2 to convert photos to SBS in a few seconds; the author states video is too difficult to support for now, Android is slower than the iOS version, and large images may crash some phones — [DepthMaker help page](https://stereo.jpn.org/eng/android/help/dptmaker/index.html)
- **[vendor]** Leia's LeiaPlayer on the Lume Pad tablets converts 2D video to 3D in real time, leaving the file untouched — [Leia support](https://support.leiainc.com/lume-pad/apps/leiaplayer/2d-to-lightfield-image-conversion) (extract; the page blocked direct reading)
- **[doc]** An open-source Android TV player fork lists real-time 2D-to-3D by depth estimation only as a to-do item; what it has today is a fixed mpv shader that repacks over-under to side-by-side — [joric/xplayer2 wiki](https://github.com/joric/xplayer2/wiki)
- **[doc]** Other real-time AI 2D-to-3D players found (Moon Player, Screenlit, CineUltra, i3D360Player) are Apple-platform listings; no Android version was confirmed — [Moon Player, App Store](https://apps.apple.com/app/moon-player-ai-enhanced-3d/id6475702609), [Screenlit, App Store](https://apps.apple.com/ca/app/screenlit/id6499478407) (extracts)

### Inferences
- The products that work target 1080p glasses fed by 24 to 30 fps video, not a 4K60 stream; none claims 60 fps conversion.
- VITURE's "S23 or newer" recommendation implies the Snapdragon 8 Gen 2 is its comfortable floor; the S22 Ultra's 8 Gen 1 sits just under it.
- XPlayer2 offering a PC-side mode for the same feature is a signal that makers themselves see the phone as the weak place to run depth.

### Gaps
- No independent test of frame rate, latency, heat or battery for any of these apps was found; store reviews were not read.
- No open-source Android project that performs real-time depth-based stereo on video with published performance was found.
- The chip and the depth model behind Leia's real-time video conversion were not verified; a third-party listing seen in search results named a Snapdragon 888 for the Lume Pad 2, so it is not evidence about the Snapdragon 8 Gen 1.
- A Qualcomm developer post of September 2026 on an "Adreno Neural Fusion SDK" appeared in results but was not read ([Qualcomm developer blog](https://www.qualcomm.com/developer/blog/2026/09/introducing-adreno-neural-fusion-sdk-for-snapdragon-mobile-platforms)).

---

## 8. Depth-image-based rendering cost on a mobile GPU, known artifacts, and how much depth resolution is enough

### Takeaway
The warp itself is cheap compared with depth estimation: Meta's Passthrough+ did depth-based stereo view synthesis at 72 Hz for about 200 mW on a Snapdragon 835 using a coarse depth proxy. Low-resolution depth (around 392 to 518 pixels) is the norm even for HD and 4K video; the known costs are edge halos, stretched or blended disocclusions, broken thin structures and flicker.

### Cited Findings
- **[measured]** Passthrough+ (Meta, 2020, shipped on Oculus Quest): temporally stable stereoscopic passthrough at 72 Hz with only 200 mW on a Snapdragon 835; pipeline = coarse 3D proxy computed on the video-encoder hardware (depth from motion vectors), depth densification and filtering, stereoscopic texturing, spatio-temporal upsampling — [Meta research page](https://ai.meta.com/research/publications/passthrough-real-time-stereoscopic-view-synthesis-for-mobile-mixed-reality/), [paper PDF](https://research.facebook.com/file/2960972067515127/Passthrough-Real-time-Stereoscopic-View-Synthesis-for-Mobile-Mixed-Reality-v2.pdf) (extracts; PDF not opened)
- **[doc]** Proxy-guided image-based rendering for mobile devices (Pacific Graphics 2016): subsampled depth meshes cause artifacts on thin structures and poorly defined regions; it adds an extra view and depth peeling to fill disocclusion holes — [MPI Informatik paper](https://resources.mpi-inf.mpg.de/ProxyIBR/ProxyIBRCompressed.pdf) (extract)
- **[doc]** A 2014 paper targets depth-image-based rendering of Full HD video at 30 fps or more on desktop GPUs — [ISVC 2014 paper](https://web.tecgraf.puc-rio.br/~abraposo/pubs/ISVC2014/Roberto_Fernando_LNCS8887.pdf) (extract)
- **[doc]** iw3's maintainer on depth resolution: 392 is the training/evaluation size of the Depth Anything V1 metric model, 518 the size for Depth Anything relative models and all V2 models and probably the best value; higher resolution gives more detailed depth but is slower, and too high a resolution breaks the depth; sizes are rounded to multiples of 14 — [nunif discussion 168](https://github.com/nagadomi/nunif/discussions/168)
- **[doc]** iw3 notes artifacts at foreground/background edges and offers edge dilation (default 2); raising divergence makes artifacts more visible — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- **[doc]** iw3's real-time desktop mode defaults: depth model Any_V2_S, stream height 1080, stream rate 15 fps (example uses 30); real-time runs at batch size 1 and is considerably slower than file conversion — [iw3 desktop doc](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)

### Inferences
- "Enough" depth resolution in practice is a few hundred pixels on the short side (392 to 518), upsampled to the video; nobody in the sources runs depth at video resolution. For a 1,290-column eye view, a 518-wide depth map is about 2.5 display pixels per depth sample.
- On the phone the warp can be a single extra texture lookup in the existing per-eye shader (shift each pixel horizontally by a scaled depth value), so its GPU cost is small next to the lens-distortion pass already running; the expensive parts are the depth model and moving frames between the decoder, the NPU and the GPU. No source measured a 4K warp on Adreno 730.
- A simple shift warp has no real hole filling: at depth edges the background is stretched or smeared, which is exactly where sources report halos. Low depth resolution and per-frame depth noise add shimmering edges; temporal filtering (as in Passthrough+) is needed, which adds lag on fast motion.
- If depth arrives 33 to 70 ms after its frame, the app must either delay the video by two to four frames at 60 fps or apply stale depth to newer frames.

### Gaps
- No measurement of depth-warp cost (ms or watts) for a 4K frame on Adreno 730 or any recent phone GPU was found.
- The Passthrough+ per-stage timings and depth-grid size were not retrieved (the PDF redirects to a signed CDN address that I did not follow).

---

## 9. Thermal limits: sustained load on Snapdragon 8 Gen 1 phones

### Takeaway
The Galaxy S22 Ultra with Snapdragon 8 Gen 1 is documented as losing about half its GPU performance within 12 to 20 minutes of sustained load, at roughly 5 W and a 43.6 °C surface. No source measured NPU and GPU load together, so adding depth inference to a phone already at its heat limit is unquantified but points the wrong way.

### Cited Findings
- **[measured]** 3DMark Wild Life Stress Test stability of 52.5% for the S22 Ultra (49.8% for the S22+); performance fell by up to 50% within the first 20 minutes of sustained load — [HotHardware review](https://hothardware.com/reviews/samsung-galaxy-s22-ultra-and-s22-review?page=2) (extract; page blocked direct reading)
- **[measured]** The Snapdragon S22 Ultra lost 28% of its performance after four stress-test runs and settled at about 50% lost after 12 runs; the Oppo Find X5 Pro (same chip) throttled to about 36% of peak — [Android Authority](https://www.androidauthority.com/snapdragon-8-gen-1-vs-exynos-2200-3122407) (extract; page blocked direct reading)
- **[measured]** Another Wild Life stress run: best loop 9,056, worst loop 4,349, about 48% stability — [Gizmochina](https://www.gizmochina.com/?p=679685) (extract; exact article not verified)
- **[measured]** Genshin Impact for 15 minutes at maximum settings, 25 °C room: S22 Ultra averaged about 33.5 fps with dips to 26, drew 5 W, surface peaked at 43.6 °C (test by the YouTube channel Dame Tech, reported 1 March 2022) — [Notebookcheck](https://www.notebookcheck.net/Samsung-Galaxy-S22-Ultra-vs-iPhone-13-Pro-Max-Snapdragon-8-Gen-1-puts-up-a-laggy-unimpressive-show-in-Genshin-Impact-with-higher-power-consumption.604547.0.html)
- **[measured]** Another Notebookcheck report puts the Snapdragon 8 Gen 1 at about 6.3 W even while throttling in a gaming test — [Notebookcheck](https://www.notebookcheck.net/Exynos-2200-vs-Snapdragon-8-Gen-1-Samsung-s-new-chipset-fares-worse-in-early-real-world-gaming-tests.602703.0.html) (extract)
- **[measured]** A March 2026 arXiv study of sustained on-device language-model inference (Galaxy S24 Ultra, iPhone 16 Pro and others) found thermal throttling, not raw compute, to be the dominant constraint, and notes that phone battery APIs are unreliable for per-component power — [arXiv 2603.23640](https://arxiv.org/html/2603.23640v1) (extract)
- **[anecdote]** A blog claims phone chips dissipate 4 to 8 W in heavy inference while a phone body sustains only 2 to 3 W within skin-temperature limits (no method given) — [omr.it.com blog](https://omr.it.com/blog/thermal-throttling-mobile-llm-inference/) (extract)
- **[vendor]** VITURE warns that its on-phone conversion may significantly increase battery use — [VITURE Academy](https://www.viture.com/academy/xr_glasses/immersive_3d_android)
- **[vendor]** Google states NPUs are more power-efficient than CPUs and GPUs per unit of work, without figures — [Google Developers Blog](https://developers.googleblog.com/en/unlocking-peak-performance-on-qualcomm-npu-with-litert/)

### Inferences
- All heat sources share one phone body. If 4K60 decode plus rendering already holds the phone at its thermal cap, any NPU power added on top must be paid for by a lower GPU budget; inside a closed Cardboard-type viewer cooling is worse than in the open-air tests above.
- The published NPU timings were taken on an idle reference device; under the throttled state documented above, depth inference times would rise as well.

### Gaps
- No measurement of NPU power draw for continuous depth inference on any Snapdragon, and none of combined NPU + GPU + video decoder load on a Snapdragon 8 Gen 1, was found.
- The 2022 throttling tests predate later Samsung firmware; no retest was found.

---

## 10. Bottom line: is on-phone conversion realistic compared with converting on the PC (RTX 2070)?

### Takeaway
On-phone conversion on a Snapdragon 8 Gen 1 is possible only in reduced form (about 15 to 30 depth updates per second with Depth Anything V2 Small, or 60 with a much coarser model) and adds heat to a phone already at its limit. Converting on the PC, or playing real 3D discs on the PC, costs the phone nothing extra and is the realistic choice.

### Cited Findings
- **[vendor, measured by the vendor]** Phone: Depth Anything V2 Small at 518x518 = 66 to 72 ms float, 33.5 ms w8a16 on the Snapdragon 8 Gen 1 NPU; MiDaS-small at 256x256 = 1.5 to 5.3 ms — [Qualcomm Depth-Anything-V2](https://huggingface.co/qualcomm/Depth-Anything-V2), [Qualcomm Midas-V2](https://huggingface.co/qualcomm/Midas-V2)
- **[measured]** Phone heat: about 50% GPU performance lost under sustained load on the S22 Ultra — [HotHardware](https://hothardware.com/reviews/samsung-galaxy-s22-ultra-and-s22-review?page=2), [Android Authority](https://www.androidauthority.com/snapdragon-8-gen-1-vs-exynos-2200-3122407) (extracts)
- **[vendor]** Shipping phone apps publish no frame rates and recommend newer phones (Galaxy S23+) — [VITURE Academy](https://www.viture.com/academy/xr_glasses/immersive_3d_android); one of them offers a PC mode specifically to keep the phone cool — [XPlayer2 site](https://xplayer2-landing.pages.dev/)
- **[doc]** PC: iw3's desktop mode produces half SBS in real time with Depth Anything V2 Small by default; its documentation shows an example estimate of about 30 fps without naming the GPU, and warns real-time is much slower than file conversion — [iw3 desktop doc](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- **[anecdote]** PC file conversion with iw3: about 9 fps at 1080p and 4 fps at 4K on a laptop RTX 3070 8 GB (settings unknown) — [Reddit r/Xreal thread](https://www.reddit.com/r/Xreal/comments/1jv0mpi/converting_2d_video_to_3d_video/) (extract)
- **[doc]** Real 3D films need no conversion at all: MPC-BE or PotPlayer decode MVC and output over-under or SBS live — [r/htpc wiki 3D](https://r-htpc.github.io/wiki/3d), [SVP forum](https://www.svp-team.com/forum/viewtopic.php?id=4163)

### Inferences
- Cost of doing it on the phone: an NPU model running continuously (extra watts, unmeasured), up to about 0.5 GB extra memory, frame copies between decoder, NPU and GPU, two to four frames of added delay or visibly lagging depth, and the edge artifacts of a simple warp. Benefit: the stream stays a full-resolution 2D picture, and 3D can be switched on for any content without touching the PC.
- Cost of doing it on the PC: GPU time on the RTX 2070 (competing with a game if one is running) and a half-SBS or half-TB stream, which at 4K still exceeds what the phone can show per eye (question 3). The phone's work is unchanged.
- Ranking for this setup: (1) real 3D Blu-ray played on the PC as half TB/SBS at 4K, best quality, zero phone cost; (2) AI conversion on the PC, offline for films or real-time for other content; (3) on-phone conversion, only worth a prototype at low depth rate and low input size, and only if testing shows the phone has thermal headroom, which the published data suggests it does not.

### Gaps
- No real-time depth-conversion frame rate for an RTX 2070 was found in this lane (another researcher covers real-time PC tools).
- No one has published an on-phone conversion measurement at 4K60 input; the bottom line rests on model-only timings plus thermal data from 2022 gaming tests.
- Sites skipped because they refused a normal fetch (HTTP 403): forum.kodi.tv, kodi.wiki, androidauthority.com, hothardware.com, support.leiainc.com. Statements from them above come from search-result extracts and are marked.

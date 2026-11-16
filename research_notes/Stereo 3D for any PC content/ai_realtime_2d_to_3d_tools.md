# Real-time AI 2D-to-3D (SBS) conversion tools for Windows — state as of 16 November 2026

Reading notes for the report writer:

- Labels used below: **[measured-dev]** = number published by the tool's developer from their own test; **[measured-user]** = number reported by a user in an issue thread or review; **[vendor claim]** = marketing or documentation statement with no test behind it; **[snippet]** = taken from a search-result summary because the page itself could not be opened (treat as lower confidence).
- Sites that refused or failed and were skipped (no bypass attempted): support.leiainc.com (HTTP 403), lp.support.immersity.ai (TLS handshake failure), acer.com/us-en/spatiallabs (timeout), news.samsung.com/ca (timeout), techspot.com (HTTP 403), viture.com academy SpaceWalker Windows page (HTTP 404), the guessed 3D Game Bridge GitHub URL (HTTP 404). Reddit was not queried.
- No tool has published a test with a game running on the same GPU. Every frame-rate figure below is for the converter alone unless stated.

## 1. Which tools exist and are current?

### Takeaway
Two free open-source tools do exactly the job on Windows and are actively maintained: **Desktop2Stereo** (latest v2.5.0, 7 July 2026) and **iw3 desktop** in nagadomi/nunif (commits up to 15 November 2026); both capture the screen, run a Depth Anything-class model and show a half-SBS / full-SBS picture in a window that a streaming host can capture. Everything else is either a paid generic converter (Stream to 3D, Pling3D), offline-only (Owl3D, VisionDepth3D), far too laggy for games (StereoLift Live, ~8 s), or tied to specific hardware (Viture, Xreal, Samsung Odyssey 3D, Acer SpatialLabs, Leia); **Tekno3D's public site shows no stereoscopic product at all**.

### Cited Findings

**Desktop2Stereo (lc700x) — free, MIT, the only tool with published RTX 2070 numbers**
- Describes itself as a universal real-time 2D-to-3D app for AMD, NVIDIA, Intel, Qualcomm and Apple GPUs on Windows, macOS and Ubuntu, using monocular depth models; licence MIT — [README](https://github.com/lc700x/desktop2stereo)
- Latest release v2.5.0 published 2026-07-07; previous: v2.4.2 (2026-05-16), v2.4.1 (2026-04-25), v2.4.0 (2026-03-09), v2.3.9 (2026-02-03), v2.3.8 (2025-12-21). Repository last pushed 2026-07-31, 172 stars, 3 open issues (GitHub API, read 16 Nov 2026) — [Releases](https://github.com/lc700x/desktop2stereo/releases)
- No release in the 4 months since July 2026, but the issue tracker still had activity in September–October 2026 — [Issue #17](https://github.com/lc700x/desktop2stereo/issues/17)
- Output formats: Half-SBS (16:9, the default for most VR devices), Full-SBS (32:9), TAB (16:9), and a depth-map debug view — [README](https://github.com/lc700x/desktop2stereo)
- Ways the picture reaches a screen: (a) **Local Viewer** — a "Stereo Viewer" window meant for a second or virtual display; (b) **3D Monitor** mode (Windows only) — fullscreen on the same monitor with no virtual display driver, the viewer hidden from its own capture; (c) **OpenXR Link** to a headset through Virtual Desktop VDXR / Meta Link / Pico Connect; (d) RTMP streamer (stated latency 1–3 s); (e) MJPEG streamer on port 1122 — [README](https://github.com/lc700x/desktop2stereo)
- 3D Monitor mode arrived in v2.3.5 and "no need to install VDD anymore. The Viewer window will be hided from screen capture" (developer, 21 Oct 2025) — [Issue #5](https://github.com/lc700x/desktop2stereo/issues/5)
- Since v2.4.0 it picks the main monitor as input and a "(VDD) Extend Monitor" as the stereo output by default, and shows latency in the viewer title and an on-screen overlay — [Releases](https://github.com/lc700x/desktop2stereo/releases)
- For Full-SBS at the same per-eye resolution as a 4K main screen, the second screen must be 7680x2160 — [README](https://github.com/lc700x/desktop2stereo)
- Capture back ends: DXCamera (DXGI Desktop Duplication, highest FPS), WindowsCapture (Windows Graphics Capture API), WindowsCaptureCUDA (GPU-side, NVIDIA), DesktopDuplication (no cursor overlay); monitor or single-window capture — [README](https://github.com/lc700x/desktop2stereo)
- Proper support for Lossless Scaling (frame generation/upscaling applied to the Stereo Viewer window) was added in v2.3.8 — [Releases](https://github.com/lc700x/desktop2stereo/releases)

**iw3 desktop (nagadomi/nunif) — free, MIT, most actively developed**
- iw3 desktop "converts the PC desktop into 3D in real time" and streams it as MJPEG over Wi-Fi to a VR browser, or renders it in a local window (`--local-viewer`); video only, no audio or remote input; "primarily intended for full-screen playback of images and videos" — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- Half SBS is the default; `--full-sbs` switches to full SBS. No top-and-bottom option is documented for desktop mode — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- Defaults are `--stream-fps 15` and `--stream-height 1080`; the browser path does not work reliably above 30 FPS — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- The Local Viewer is a plain window that the user makes fullscreen (F11) for Virtual Desktop, Bigscreen or 3D-monitor companion software to mirror; `--uncap-fps` renders beyond the display refresh rate — [nunif issue #574](https://github.com/nagadomi/nunif/issues/574), [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- Windows capture back ends: `wc_mp` (Windows Capture, separate process) and `wc_cuda` (Windows + NVIDIA, no CPU copies; merged 23 Feb 2026) — [PR #628](https://github.com/nagadomi/nunif/pull/628)
- Repository last pushed 2026-11-15, 3,570 stars; a WebXR-player integration for desktop mode was merged on 15 Nov 2026 — [nunif repo](https://github.com/nagadomi/nunif), [PR #765](https://github.com/nagadomi/nunif/pull/765)
- iw3 README still says "This project is under construction" and carries no version numbers — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)

**Stream to 3D (IWAHDK LTD) — paid, generic, has a non-AI "Temporal" mode**
- Windows software that plays, streams and converts 2D video to stereoscopic 3D locally; Live Sources include an entire PC display or a region, webcams and capture devices; released 29 Aug 2023, current release 6.2 — [Steam page](https://store.steampowered.com/app/2494510/)
- Two methods: **Temporal** (efficient, no AI GPU needed, relies on motion in the footage) and **Depth Guided** (local AI depth estimation, Quality and Performance modes); the depth model is not named — [itch.io page](https://iwantaholodeck.itch.io/stream-to-3d-standalone)
- "No GPU guarantees real-time Depth Guided performance for every source"; the optional accelerated Depth Guided path requires a GeForce RTX 30-series or newer, Windows 11 24H2+ and a separate NVIDIA download — [Steam page](https://store.steampowered.com/app/2494510/)
- Outputs: full and half SBS, full and half top-and-bottom, upscaled half formats, anaglyph; a Network Stream sends the result to another device on the LAN — [Steam page](https://store.steampowered.com/app/2494510/)
- Standalone build is v6.2.0, page updated in mid-November 2026 — [itch.io page](https://iwantaholodeck.itch.io/stream-to-3d-standalone)
- Steam rating "Mixed", 54% positive of 35 reviews — [Steam page](https://store.steampowered.com/app/2494510/)

**Pling3D — "Live 3D" screen mode, Mac and PC**
- AI 2D-to-3D system with a video converter and a **Live 3D** mode: pick a display to capture and a display where the SBS output appears; recommended setup is a second virtual display; described as for "movies and games, not desktop work" (blog post dated 14 Feb 2026) — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)
- Known issues listed by the author: multiple cursors, a 2D overlay cursor that cannot be hidden, maximising windows may break SBS mode — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)

**StereoLift Live — free early access, unusable for games**
- Windows/Linux app with a native Meta Quest viewer; NVIDIA GPU does the conversion; full SBS 1920x1080 per eye; launched 2026 — [Product Hunt](https://www.producthunt.com/posts/stereolift-live)
- The 3D mode "runs about eight seconds behind the PC" — [Product Hunt](https://www.producthunt.com/posts/stereolift-live)

**Robbins 3D Viewer — converts an HDMI capture-card feed**
- Converts a live HDMI feed (through a UVC capture device) to OU or SBS 3D for VR software or 3D projectors; compatibility table says Games OK, Desktop OK, Movie apps black screen (HDCP) — [itch.io page](https://robbins3d.itch.io/robbins3dviewer)

**Offline-only tools (no real-time screen mode found)**
- Owl3D: the site describes file conversion only; it has a "Live 3D Monitor" menu link that the page does not describe as real-time screen conversion — [owl3d.com](https://www.owl3d.com/)
- VisionDepth3D: a "hybrid 2D-to-3D converter" for video files with 20+ depth models; has a real-time *preview* but no desktop-capture mode; latest v5.2 (about September 2026) — [itch.io page](https://visiondepth3d.itch.io/visiondepth3d)

**Tekno3D — not a 2D-to-3D tool, as far as public pages show**
- tekno3d.com's home page covers VESAI (Video Enhance Studio AI), an SDR-to-HDR converter and upscaler, plus cloud and AI-generation tools; it mentions no depth models, SBS/TAB output, VR or XR — [tekno3d.com](https://tekno3d.com/)
- The shop lists seven products, all HDR/upscaling/AI-generation/LUT items; the only "3D" is "3D LUTs" — [tekno3d.com/shop](https://tekno3d.com/shop/)
- The features page lists "Real-Time HDR Preview" and "3D Audio & Spatial" but no stereoscopic conversion or screen capture — [tekno3d.com/features](https://tekno3d.com/features/)
- The about page lists no stereoscopic, VR or XR product; company is Tekno3D Labs LLC — [tekno3d.com/about](https://tekno3d.com/about/)
- The company's YouTube channel listed four videos on 16 Nov 2026, all about HDR-X Video Converter and AI video generation — [TEKNO3D Labs channel](https://www.youtube.com/@TEKNO3DLabs)
- [snippet] Tekno3D pages use "Get your license today" wording and its older HDR-X Video Converter lists "Logo Watermarks" as a feature — [HDR-X product page](https://tekno3d.com/product/hdr-x-video-converter-48-hours-license-2/)

**XR-glasses features (hardware-tied)**
- VITURE Immersive 3D: real-time 2D-to-3D inside the SpaceWalker app for iPhone, Mac and Windows; Movie Mode and Game Mode; listed as compatible with VITURE Pro and earlier VITURE glasses; "100% FREE" — [VITURE blog](https://www.viture.com/en-US/blog/a-worlds-first-turn-2d-into-magical-3d-in-real-time)
- XREAL Real 3D: conversion runs on the glasses' own X1 chip (NPU depth estimation on every incoming frame), needs no PC software; launched on the XREAL 1S in January 2026, then One and One Pro (article dated 30 Jan 2026) — [Road to VR](https://roadtovr.com/xreal-ar-glasses-real-time-3d-conversion)
- [snippet] RayNeo Air 4 Pro converts 2D to 3D on a Pixelworks chip inside the glasses; Rokid models with 2D-to-3D conversion are mentioned without detail — [We Must Be Geeks comparison](https://www.wemustbegeeks.com/?p=6729)

**3D-monitor vendor software (hardware-tied)**
- [snippet] Acer SpatialLabs Go: "AI technology that makes it possible to generate stereoscopic 3D content from almost anything that can be displayed in full-screen, all at the press of a button", on Acer SpatialLabs devices — [Acer SpatialLabs](https://www.acer.com/us-en/spatiallabs)
- [snippet] Samsung Odyssey 3D: AI conversion applies to full-screen video while the Odyssey 3D Hub runs; 3D gaming only for games listed in the Hub — [Laptop Outlet](https://www.laptopoutlet.co.uk/blog/samsung-odyssey-3d.html), [Samsung Canada newsroom](https://news.samsung.com/ca/samsung-launches-next-gen-odyssey-gaming-monitors-that-showcase-immersive-3d-and-oled-excellence)
- A Leia/Immersity app page named "Moonlight3D" exists (a Moonlight client for Leia displays), but both hosts refused the request, so its function is unverified — [Leia support](https://support.leiainc.com/platform/apps/moonlight3d)

**Non-AI alternatives that inject into the game (for contrast)**
- [snippet] SuperDepth3D (ReShade) is a "depth map based 3D" shader that uses the game's own depth buffer and outputs a side-by-side picture; some games' depth buffers cannot be read at all — [ReShade forum thread](https://reshade.me/forum/shader-presentation/2128-3d-depth-map-based-stereoscopic-shader)
- [snippet] wiz3D is an open-source stereoscopic wrapper based on iZ3D that hooks game graphics APIs to render true stereo — [TechSpot](https://www.techspot.com/news/112325-open-source-project-wants-bring-stereoscopic-3d-gaming.html)

### Inferences
- For "any on-screen content to SBS, captured by Sunshine", the practical shortlist is Desktop2Stereo and iw3 desktop; Stream to 3D and Pling3D are the paid fallbacks. The XR-glasses and 3D-monitor features cannot feed a phone VR viewer because they need the vendor's display.
- Desktop2Stereo's **3D Monitor** mode (fullscreen SBS on the main display, viewer hidden from its own capture) is the simplest fit for a streaming host, because the host then captures the primary display as usual.
- The Tekno3D watermark mentioned in the brief most likely came from Tekno3D's HDR software (HDR-X / VESAI), or from a product that is not on its public site; I could not tie it to any 2D-to-3D tool.

### Gaps
- Rokid's and RayNeo's features were not verified from primary sources.
- Acer SpatialLabs TrueGame, Leia/Immersity Moonlight3D, 3D Game Bridge and Lenovo's 3D software were not verified: the pages were blocked, timed out or not found, and I did not search further.
- Pling3D's developer, price and download channel are not stated in the one source found.
- No Steam, itch or Patreon tool beyond those listed turned up; GitHub repository search by keyword returned nothing useful, so smaller open-source projects may exist that I missed.

## 2. Which depth models, at what internal resolution, with which back end, and what frame rates on RTX 20/30-series cards (and what happens when the GPU is shared with a game)?

### Takeaway
Both open-source tools default to **Depth Anything V2 Small** at a low fixed depth resolution (336 in Desktop2Stereo, 392 in iw3's test), where the model alone runs at 120–200 FPS on an RTX 3070 Ti; the frame rate is limited by capture and by warping at the output resolution, not by the model. On an **RTX 2070 with nothing else running**, Desktop2Stereo's developer measured 57 FPS at 1080p, 56 FPS at 1440p and only 34 FPS at 3840x2160 — so 4K60 conversion is out of reach on this card before a game or NVENC is added, and nobody has published a number with a game sharing the GPU.

### Cited Findings

**Models and back ends**
- Desktop2Stereo default model is `depth-anything/Depth-Anything-V2-Small-hf`, default depth resolution 336; it also offers Depth Anything V2 Base/Large and metric variants, Video Depth Anything S/B/L, Depth Anything 3 (Small to Giant), Distill-Any-Depth, DPT-DINOv2, MiDaS/DPT, ZoeDepth and Depth Pro ("Slow, NOT recommended") — [README](https://github.com/lc700x/desktop2stereo)
- Desktop2Stereo back ends: CUDA, **TensorRT** (NVIDIA, Windows/Ubuntu), torch.compile, DirectML, ROCm 7, OpenVINO, CoreML; the optimisers "can typically increase the output FPS by 30%~50%" [vendor claim] — [README](https://github.com/lc700x/desktop2stereo)
- TensorRT covers all Depth Anything 3 models since v2.4.0 (March 2026) — [Releases](https://github.com/lc700x/desktop2stereo/releases)
- iw3 desktop defaults: `--depth-model Any_V2_S --divergence 1 --convergence 1`; its model list covers ZoeDepth, Depth Anything V1/V2/V3, Distill Any Depth, Video Depth Anything (including streaming variants `VDA_Stream_*`) and Depth Pro — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md), [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- iw3 does not mention TensorRT; its speed-up is `torch.compile`, which raised 44 FPS to 54 FPS on a Linux RTX 3070 Ti (Aug 2025) [measured-dev] — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458)
- A Desktop2Stereo user says only Desktop2Stereo has TensorRT and torch.compile and so gives "more performances that Iw3" (May 2026) [user anecdote] — [Issue #13](https://github.com/lc700x/desktop2stereo/issues/13)
- iw3 creates the second view with a trained warping network (`row_flow_v3` by default; `mlbw_l2/l4` multi-layer backward warping; `forward_fill` non-ML); depth is estimated at a fixed low resolution while "warping (stereo generation) operates at the original high resolution" — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md), [nunif issue #619](https://github.com/nagadomi/nunif/issues/619)
- Stream to 3D does not name its depth model — [itch.io page](https://iwantaholodeck.itch.io/stream-to-3d-standalone)
- XREAL Real 3D runs depth estimation on the X1 chip's NPU — [Road to VR](https://roadtovr.com/xreal-ar-glasses-real-time-3d-conversion)

**Speed of the depth model by itself**
- Any_V2_S at resolution 392, batch size 1, on an RTX 3070 Ti: about 120 FPS for the model alone (March 2025) [measured-dev] — [nunif issue #319](https://github.com/nagadomi/nunif/issues/319#issuecomment-2702759205)
- "any_v2_s can reach around 160–200 FPS" (February 2026) [measured-dev, GPU not restated] — [nunif issue #619](https://github.com/nagadomi/nunif/issues/619#issuecomment-3956942849)
- Skipping depth estimation on alternate frames would improve total FPS by "only about 10-20%", because capture, memory transfer and encoding dominate — [nunif issue #619](https://github.com/nagadomi/nunif/issues/619#issuecomment-3904066866)
- [snippet] A TensorRT port reports about 3 ms per frame for the Small model at 518x518 on an RTX 4090 (FP16, including pre/post-processing) — [depth-anything-tensorrt mirror](https://github.imc.re/spacewalk01/depth-anything-tensorrt)

**RTX 2070 — the card in question**
- Desktop2Stereo v2.4.1 (25 Apr 2026), RTX 2070, WindowsCaptureCUDA, Depth-Anything-V2-Small, Local Viewer mode, input resolution = output resolution, other defaults [measured-dev]:
  - 3840x2160: **34 FPS**, 110 ms latency
  - 2560x1440: **56 FPS**, 16 ms latency
  - 1920x1080: **57 FPS**, 10 ms latency
  — [Release v2.4.1](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.1)
- Desktop2Stereo v2.4.2 (16 May 2026), RTX 2070, WindowsCaptureCUDA, Depth-Anything-V2-Small, **OpenXR Link** mode: 3840x2160 at **60 FPS**, 89 ms latency [measured-dev]. This is the headset path, not the window a streaming host would capture — [Release v2.4.2](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.2)
- Neither release states the CPU, the GPU load, or whether anything else was using the GPU — [Release v2.4.1](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.1)
- No iw3, Stream to 3D or Pling3D figure for an RTX 2070 was found.

**Other RTX 20/30-series reports**
- RTX 2080 Ti, Desktop2Stereo, September 2025 (before TensorRT): "only 20 FPS" with the ordinary model; the user expected about 50 with TensorRT [measured-user] — [Issue #4](https://github.com/lc700x/desktop2stereo/issues/4)
- Developer reply (23 Sep 2025): TensorRT helps a lot with large models, "but at 4K the bottleneck is still the screen-capture speed (~30 FPS)" — [Issue #4](https://github.com/lc700x/desktop2stereo/issues/4#issuecomment-3323430251)
- RTX 3070 Ti, iw3 desktop, 1920x1080 desktop, March 2025: 14 FPS at first release, 24 FPS after a JPEG fix, 48 FPS after parallelising capture and conversion; "Estimated FPS = 40-50" [measured-dev] — [nunif issue #319](https://github.com/nagadomi/nunif/issues/319#issuecomment-2707004750)
- RTX 3060, iw3 desktop, first days of the feature (6 Mar 2025): 7–9 FPS [measured-user, very early build] — [nunif issue #319](https://github.com/nagadomi/nunif/issues/319#issuecomment-2703990682)
- RTX 3060 (Windows 11, Core i9), iw3 desktop, August 2025: 10–15 FPS in the browser, 20–25 FPS on the dev branch, **27–32 FPS in Local Viewer**, output to Xreal One Pro glasses in half or full SBS [measured-user] — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3194173842)
- RTX 4070 Ti, iw3 desktop, March 2025: about 20–30 estimated FPS on a higher-resolution desktop; RTX 4090: about 27 FPS streamed [measured-user, early builds] — [nunif issue #319](https://github.com/nagadomi/nunif/issues/319#issuecomment-2708728437)
- iw3 Local Viewer rendering alone (noise tensors, no conversion) on RTX 3070 Ti after PR #629 (Feb 2026): 950 FPS at 3840x1080, 293 FPS at 7680x2160; the author adds "rendering 4K SBS with the 3D conversion load is probably unrealistic" [measured-dev] — [PR #629](https://github.com/nagadomi/nunif/pull/629)
- With a heavier model (VDA_Stream_B), a user got about 23 FPS, rising to about 42 FPS when depth is computed every second frame and about 70 FPS at every fifth (April 2026; GPU not stated in that comment) [measured-user] — [nunif issue #619](https://github.com/nagadomi/nunif/issues/619#issuecomment-4183087810)

**Newer cards, for scale (Desktop2Stereo Benchmark.md, undated, model not named, capture set to 60 FPS)**
- RTX 5070 Ti: 1080p in → 1080p out, depth resolution 384: 31 FPS, 0.07 s latency, GPU 23%; 4K → 4K: 15 FPS, 0.2 s, GPU 25% [measured-dev] — [Benchmark.md](https://github.com/lc700x/desktop2stereo/blob/main/Benchmark.md)
- RX 9060 XT: 1080p → 1080p at depth resolution 384: 40 FPS, 0.06 s, GPU 71%; at depth resolution 192: 48 FPS, GPU 35% [measured-dev] — [Benchmark.md](https://github.com/lc700x/desktop2stereo/blob/main/Benchmark.md)
- These figures are far below the April 2026 release numbers (34 FPS at 4K on an RTX 2070), so the table appears to predate the v2.4.x capture rewrite — compare [Benchmark.md](https://github.com/lc700x/desktop2stereo/blob/main/Benchmark.md) with [Release v2.4.1](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.1)

**Vendor hardware guidance (shows how heavy vendors consider the task)**
- VITURE Immersive 3D on Windows: "RTX 4060 or better" recommended, RTX 4080 or better for the best experience — [VITURE blog](https://www.viture.com/en-US/blog/a-worlds-first-turn-2d-into-magical-3d-in-real-time)
- [snippet] Samsung Odyssey 3D AI video conversion: NVIDIA RTX 3080 or higher — [Reviewed](https://reviewed.com/gaming/content/samsung-odyssey-3d-g90xf-monitor-4k), [SamMobile](https://www.sammobile.com/news/the-best-samsung-odyssey-3d-feature-needs-beefy-nvidia-gpu/)
- Stream to 3D: accelerated Depth Guided needs RTX 30-series or newer — [Steam page](https://store.steampowered.com/app/2494510/)
- Pling3D's author gives estimates, not tests: entry/mid discrete GPU about 25–60 FPS live at 1080p; mainstream current GPU about 60 FPS [vendor claim] — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)

**When the GPU is shared with other work**
- Pling3D on PC "uses the GPU and VRAM, so it shares resources with games, which may lose FPS" — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)
- An iw3 user saw the converter's frame rate fall "the moment i watch youtube"; the developer attributed instability to "the load from other programs, such as video player with hardware acceleration" (March 2025) — [nunif issue #319](https://github.com/nagadomi/nunif/issues/319#issuecomment-2727641775)
- The RTX 3060 user's 27–32 FPS was measured "when similar video is playing on Youtube", i.e. with only a video decode competing — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3194173842)
- [snippet] VITURE's own SpaceWalker documentation advises against demanding games inside the app, recommending 1080p or lower and 30 fps or less — [VITURE SpaceWalker Desktop docs](https://www.viture.com/academy/spacewalker/desktop)

### Inferences
- On an RTX 2070 that also runs the game and NVENC, 3840x2160 SBS conversion at 60 fps is not achievable: the converter alone reaches 34 FPS at 4K with the GPU otherwise free. The headroom exists only at 1080p–1440p, where the idle-GPU result is 56–57 FPS (apparently close to a 60 Hz capture ceiling).
- A game that already pushes the GPU to its limit leaves the converter competing for the same compute and VRAM; every source that mentions sharing reports the frame rate dropping. A realistic expectation is 1080p conversion at 30–60 fps with a light game, and the game's own frame rate falling too. This is an inference; no source measured it.
- The cheapest pipeline for a phone viewer that shows half-SBS is: game at 1080p, converter producing a 1920x1080 half-SBS picture (960x1080 per eye), host encoding that at 1080p. Sending it inside a 3840x2160 stream adds encoder load without adding detail.
- The 34 → 60 FPS difference between Local Viewer and OpenXR Link at 4K suggests the Local Viewer's window presentation, not the model, is what limits 4K.

### Gaps
- No measurement anywhere of converter frame rate, game frame rate, VRAM use or GPU temperature with a game and NVENC running at the same time on any card.
- No published GPU-load or VRAM figure for Desktop2Stereo on the RTX 2070, and no post-February-2026 end-to-end FPS table for iw3 desktop.
- Desktop2Stereo links a fuller benchmark on a Feishu wiki from release v2.3.9; I did not open it.
- TensorRT gain for Depth Anything V2 Small specifically on Turing cards is not documented; the 30–50% figure is a general claim.

## 3. What latency do they add, and is it acceptable for a fast game (football, racing)?

### Takeaway
The only instrumented figures are Desktop2Stereo's own on-screen latency readings on an RTX 2070: **10 ms at 1080p, 16 ms at 1440p, 110 ms at 4K** (Local Viewer), and 89 ms at 4K in OpenXR Link; an iw3 user estimated 50–150 ms on an RTX 3060. So at 1080p–1440p the added delay is about one 60 Hz frame and plausibly playable, while 4K conversion adds roughly six to seven frames — too much for a fast game — and all of this sits on top of the streaming chain's own delay.

### Cited Findings
- Desktop2Stereo, RTX 2070, Local Viewer, Depth-Anything-V2-Small: 10 ms at 1920x1080, 16 ms at 2560x1440, 110 ms at 3840x2160 [measured-dev; method not described] — [Release v2.4.1](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.1)
- Same card in OpenXR Link mode at 3840x2160: 89 ms; an RX 9060 XT in the same test: 16 ms [measured-dev] — [Release v2.4.2](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.2)
- v2.4.1 states "Reduce conversion latency by 50% and enhance FPS"; v2.4.0 added the latency read-out to the viewer title and overlay — [Releases](https://github.com/lc700x/desktop2stereo/releases)
- Older Desktop2Stereo table (undated): 0.06–0.07 s at 1080p and 0.17–0.3 s at 4K on an RTX 5070 Ti [measured-dev] — [Benchmark.md](https://github.com/lc700x/desktop2stereo/blob/main/Benchmark.md)
- Desktop2Stereo's RTMP streaming mode has 1–3 s latency; the MJPEG mode is described only as "lower latency" — [README](https://github.com/lc700x/desktop2stereo)
- iw3 Local Viewer on an RTX 3060: "the latency is minimal at 50-150ms only" (Aug 2025) [user estimate, not instrumented] — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3194173842)
- iw3 developer on adding depth frame-skipping with buffering: "real-time responsiveness will be reduced, so gaming and mouse interaction will likely be difficult" (March 2026) — [nunif issue #619](https://github.com/nagadomi/nunif/issues/619#issuecomment-4116602054)
- iw3 desktop docs give no latency figure and describe the mode as intended for full-screen video and images — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- StereoLift Live's 3D mode is about eight seconds behind the PC — [Product Hunt](https://www.producthunt.com/posts/stereolift-live)
- VITURE says only that Game Mode "minimizes latency"; no number — [VITURE blog](https://www.viture.com/en-US/blog/a-worlds-first-turn-2d-into-magical-3d-in-real-time)
- XREAL said in January 2026 it was "still investigating" Real 3D's latency — [Road to VR](https://roadtovr.com/xreal-ar-glasses-real-time-3d-conversion)
- XREAL Real 3D drops the glasses from 120 fps to 30 fps: "shooters, racers, or any other game that requires a high frame rate will look choppy at best or like a slideshow at worst" (review, 8 Apr 2026) — [GameSpace](https://gamespace.com/reviews/living-in-my-gamespace-xreal-1s-xr-glasses-review/)
- Robbins 3D Viewer claims "extremely low latency" with no figure — [itch.io page](https://robbins3d.itch.io/robbins3dviewer)

### Inferences
- The converter is one more capture-process-present stage inserted before the streaming host's own capture and encode. At 1080p on an RTX 2070 the reported 10 ms is under one 60 Hz frame; in practice the extra window presentation and second capture will likely round it up to one or two frames (17–33 ms).
- For football or racing, 1080p–1440p conversion looks borderline-acceptable on latency alone, provided the converter holds 60 fps; if it falls to 30–35 fps (as at 4K, or under GPU contention), motion will look choppy as well as late — the same complaint the Xreal reviewer makes about 30 fps.
- The latency figures are the tool's self-reported pipeline time on an otherwise idle GPU; under contention with a game they will rise.

### Gaps
- No independent end-to-end measurement (for example a high-speed camera, or click-to-photon) of any of these tools, alone or behind Sunshine/Moonlight.
- No statement of what Desktop2Stereo's latency number includes (capture only, or capture + inference + warp + present).
- No latency figures at all for Stream to 3D or Pling3D.

## 4. How well do they handle games (HUD and text, fast motion, thin objects) versus films and desktop use?

### Takeaway
There is no hands-on review of Desktop2Stereo or iw3 with games. What exists is consistent: the tools are built and described for films and full-screen video, and their own authors warn that **text and UI are estimated badly** and that per-frame score displays confuse scene logic; depth-edge artifacts and frame-to-frame depth flicker are known and only partly tunable. Nothing was found about thin structures such as goal nets or small distant players.

### Cited Findings
- iw3 desktop is "primarily intended for full-screen playback of images and videos", and its docs warn that depth estimation for GUI windows and text may be imperfect and can cause 3D sickness — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- iw3 developer: "in games, large score displays and similar elements may be updated every frame, so it is unclear whether scene change detection would work reliably" (April 2026) — [nunif issue #619](https://github.com/nagadomi/nunif/issues/619#issuecomment-4183568361)
- Pling3D: intended for movies and games, "not desktop work"; small white text can look distorted — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)
- Pling3D reuses one depth map for 2–4 frames in its faster modes; the fastest "may show artifacts in high-action scenes", and depth visibly lags the picture when four or more frames are recycled — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)
- Robbins 3D Viewer's author says text quality degrades at higher depth settings — [itch.io page](https://robbins3d.itch.io/robbins3dviewer)
- Edge artifacts: Depth Anything's accurate depth "causes artifacts at foreground and background edges"; iw3's `--edge-dilation` (default 2; 4 is "the most eye-friendly" but less accurate) reduces them; naive backward warping gives "lots of ghost artifacts" — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- Depth flicker: iw3 uses an exponential moving average of the depth range (`--ema-normalize`, decay 0.75–0.99); too high a decay clips when the depth range changes suddenly; scene-cut detection resets the state — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- Model character: the iw3 author finds Depth Anything models separate foreground and background more accurately but make the foreground "slightly flat", and prefers ZoeD_Any_N for 3D scenes — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- Desktop2Stereo: depth strength above the recommended 1–5 causes artifacts and distortion; a small convergence value strengthens pop-out but causes blur or ghosting at the edges; v2.4.2 added edge feathering — [README](https://github.com/lc700x/desktop2stereo), [Release v2.4.2](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.2)
- Desktop2Stereo user reports: FP16 with Video Depth Anything Metric Small produced artifacts "everywhere" (fixed in v2.4.2); background separation looked weaker than iw3's; small Video Depth Anything models came out flat under TensorRT — [Issue #12](https://github.com/lc700x/desktop2stereo/issues/12), [Issue #15](https://github.com/lc700x/desktop2stereo/issues/15), [Issue #16](https://github.com/lc700x/desktop2stereo/issues/16)
- Capture glitches in iw3: random red/blue colour flashes in Local Viewer (Aug 2025) and white frames flashing in one eye with `wc_cuda` (April 2026; fix PRs still open) — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3194718776), [nunif issue #653](https://github.com/nagadomi/nunif/issues/653)
- XREAL Real 3D on games: acceptable for slow games, choppy for shooters and racers because of the 30 fps cap — [GameSpace](https://gamespace.com/reviews/living-in-my-gamespace-xreal-1s-xr-glasses-review/)
- [snippet] VITURE's own blog says 2D side-scrollers, isometric RPGs and stylised art convert well, while realistic third-person action shows more artifacts — [VITURE blog (Beast)](https://www.viture.com/blog/best-ar-glasses-for-gaming-2026-viture-beast-igns-first-xr-review-pick)
- [snippet] A University of Derby study is cited as showing converted 2D games "do not transfer very well" to stereoscopic 3D — [Wikipedia: Stereoscopic video game](https://www.wikipedia.org/wiki/Stereoscopic_video_game)
- None of these converters documents any HUD detection or HUD-at-screen-depth handling — [README](https://github.com/lc700x/desktop2stereo), [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)

### Inferences
- Because depth comes from the final picture, HUD elements, scoreboards, subtitles and the mouse cursor are placed at whatever depth the model guesses for the pixels behind them, and can bend or swim. Geometry-based methods (game depth buffer, true stereo rendering) avoid the depth-guess problem but must inject into the game.
- With depth computed at about 336–392 pixels on the short side, structures thinner than a few source pixels at that scale (nets, wires, distant players in a wide football shot) are unlikely to get their own depth and will tend to merge with the background or shimmer. This is an inference from the depth resolution; no source tested it.
- A wide broadcast-style football camera has little depth variation and many small objects, which is close to the worst case for this technique; a cockpit or chase-camera racing view has strong, smooth depth and should convert better.

### Gaps
- No hands-on test of any PC converter with a football or racing game, and nothing on nets, crowds or small distant players.
- No comparison of Depth Anything V2 Small against Video Depth Anything or Depth Anything 3 for flicker in games.
- I could not confirm whether Desktop2Stereo fills disocclusion holes with inpainting (asked in its issue #9; the answer was not read).

## 5. Do they work with anti-cheat-protected games, and are there documented problems with fullscreen-exclusive or HDR?

### Takeaway
No source addresses anti-cheat for these converters; they read the screen through standard Windows capture interfaces rather than injecting into the game, which is the reason to expect them to be safe, but that remains an inference. Neither open-source tool documents HDR or exclusive-fullscreen behaviour; the only explicit statements are from hardware vendors (Samsung's conversion is unavailable with HDR on or with DRM content) and from the HDMI-capture tool (protected content shows a black screen).

### Cited Findings
- Desktop2Stereo captures with DXGI Desktop Duplication, the Windows Graphics Capture API, or GPU-side variants of these — [README](https://github.com/lc700x/desktop2stereo)
- iw3 desktop on Windows captures with `mss`, `wc_mp` (Windows Capture) or `wc_cuda` — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- Desktop2Stereo's README and its last eight releases do not mention games, HDR, exclusive fullscreen or anti-cheat — [README](https://github.com/lc700x/desktop2stereo), [Releases](https://github.com/lc700x/desktop2stereo/releases)
- iw3's desktop docs do not mention HDR, DRM or exclusive fullscreen; a GitHub issue search of nagadomi/nunif for "HDR desktop" and "desktop fullscreen exclusive" returned no results (16 Nov 2026) — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- Windows Graphics Capture marks the captured screen: an iw3 user describes the source display as having a "yellow border, screen recorded" — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3194173842)
- Desktop2Stereo once crashed at start with "CreateForMonitor failed with HRESULT: 800706be" on one user's system (Sept 2025, closed) — [Issue #2](https://github.com/lc700x/desktop2stereo/issues/2)
- Without a second display or the 3D Monitor mode, the viewer captures itself and duplicates endlessly — [Issue #5](https://github.com/lc700x/desktop2stereo/issues/5), [nunif discussion #527](https://github.com/nagadomi/nunif/discussions/527)
- [snippet] Samsung Odyssey 3D's AI video conversion is unavailable for DRM content or when HDR is on, and some video players are unsupported — [Samsung Canada newsroom](https://news.samsung.com/ca/samsung-launches-next-gen-odyssey-gaming-monitors-that-showcase-immersive-3d-and-oled-excellence)
- Robbins 3D Viewer: capture devices that honour HDCP give a black screen for movie apps and streaming devices; games and the desktop work — [itch.io page](https://robbins3d.itch.io/robbins3dviewer)
- [snippet] ReShade-based depth-buffer 3D depends on reading the game's depth buffer, which fails in some games — [ReShade forum thread](https://reshade.me/forum/shader-presentation/2128-3d-depth-map-based-stereoscopic-shader)

### Inferences
- Screen-capture converters behave like a recording program: they do not load code into the game, so kernel anti-cheat has nothing to object to in principle. Treat this as likely, not confirmed — no vendor or user statement was found either way.
- Desktop Duplication and Windows Graphics Capture both read the composed desktop, so a game in true exclusive fullscreen may need borderless/windowed-fullscreen mode to be captured reliably; and an HDR desktop will reach an SDR-trained depth model and an SDR viewer window with unknown tone handling. Plan to run the game in SDR, borderless, until tested.
- DRM-protected video (Netflix and similar) will capture as black, as with any screen recorder.

### Gaps
- No documentation or user report on anti-cheat (EA anti-cheat, Vanguard, EasyAntiCheat, BattlEye) with Desktop2Stereo, iw3, Stream to 3D or Pling3D.
- No documentation on HDR capture, exclusive fullscreen, variable refresh rate or frame pacing for any of the PC converters.

## 6. How do users get the SBS output into a game-streaming host (Sunshine, Apollo, Virtual Desktop, Steam Link)? Any guides?

### Takeaway
No guide combining these converters with Sunshine/Moonlight was found; the documented routes are (1) a fullscreen SBS viewer window on a **second or virtual display** that the streaming or mirroring app captures, (2) Desktop2Stereo's **3D Monitor** mode, which puts fullscreen SBS on the main display, and (3) headset-specific paths (OpenXR via Virtual Desktop, WebXR/MJPEG in a headset browser, Bigscreen). One iw3 user explicitly proposes Moonlight with a dummy display for low-latency mirroring, which is the same arrangement as the target setup.

### Cited Findings
- Desktop2Stereo's Local Viewer "needs a second or virtual display for VR"; the developer recommends the open-source Virtual Display Driver for it — [README](https://github.com/lc700x/desktop2stereo), [Issue #5](https://github.com/lc700x/desktop2stereo/issues/5#issuecomment-3320641988) (driver: [Virtual-Display-Driver](https://github.com/VirtualDrivers/Virtual-Display-Driver))
- Desktop2Stereo's 3D Monitor mode runs fullscreen on the same monitor without a virtual display, with the viewer excluded from capture — [Issue #5](https://github.com/lc700x/desktop2stereo/issues/5)
- Desktop2Stereo's OpenXR Link: set VDXR as the runtime in Virtual Desktop Streamer, connect from the headset, run Desktop2Stereo in OpenXR Link mode — [Release v2.4.2](https://github.com/lc700x/desktop2stereo/releases/tag/v2.4.2)
- iw3 developer: Virtual Desktop "requires installing a virtual display driver and making the display window full screen on it" — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3183555969)
- iw3 user (RTX 3060, Xreal One Pro): main display is the source, the Local Viewer window is moved to the glasses' display and F11 pressed; adds that Quest/Pico users with "an extra physical monitor or a low-cost dummy display dongle ... could use the Moonlight Gamestream app to mirror their PC screen into a VR headset with low latency" — [nunif issue #458](https://github.com/nagadomi/nunif/issues/458#issuecomment-3184181355)
- Step-by-step iw3 + Bigscreen guide (Nov 2025): second display or virtual display driver; run `iw3.desktop.gui` in viewer mode; put the content fullscreen on display 2; F11 on the iw3 window; enable desktop streaming in Bigscreen with view mode SBS; alternative for a 3D TV: stream the SBS desktop to a Fire TV with Parsec — [nunif discussion #527](https://github.com/nagadomi/nunif/discussions/527)
- A follow-up user (May 2026) reported the virtual display changing their headset's resolution instead of adding a display, and fullscreen causing endless duplication — [nunif discussion #527](https://github.com/nagadomi/nunif/discussions/527)
- iw3's browser route: open the HTTPS URL in the headset browser and "Enter VR"; Meta Quest's browser supports only half SBS; MJPEG, video only — [iw3 desktop docs](https://github.com/nagadomi/nunif/blob/master/iw3/docs/desktop.md)
- A feature request of 14 Nov 2026 asks for direct SteamVR output for tethered headsets, confirming the current design targets Wi-Fi browser streaming and window mirroring — [nunif issue #764](https://github.com/nagadomi/nunif/issues/764)
- Pling3D: choose a capture display and an output display; recommended a second virtual display; view through Virtual Desktop or any VR app that mirrors the monitor — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html)
- Stream to 3D: its device presets only set output resolution; a compatible player or connection is still needed; it has its own LAN "Network Stream" — [itch.io page](https://iwantaholodeck.itch.io/stream-to-3d-standalone)
- Users pair Desktop2Stereo's viewer with Lossless Scaling for frame generation, which is why the developer added explicit support — [Issue #7](https://github.com/lc700x/desktop2stereo/issues/7), [Releases](https://github.com/lc700x/desktop2stereo/releases)
- [snippet] General virtual-display recipe: create a virtual display with Virtual-Display-Driver, set it as an extended desktop, have Sunshine encode that display, run Moonlight fullscreen on the client — [Nite07 guide](https://www.nite07.com/en/posts/extended-screen/)
- [snippet] Apollo, a Sunshine fork, creates a virtual display matching the client's resolution and refresh rate automatically — [Tom's Guide forum post](https://forums.tomsguide.com/threads/i-rarely-stream-pc-games-to-my-phone-but-razer-just-convinced-me-with-pc-remote-play.550594/latest)

### Inferences
- Two layouts fit a Sunshine host: (A) the game on the physical display, the converter's SBS viewer fullscreen on a virtual display, and Sunshine set to capture the virtual display; (B) Desktop2Stereo 3D Monitor mode, so the primary display itself shows SBS and Sunshine needs no change. Layout B avoids the virtual display but means the local monitor shows the SBS picture.
- Either way the picture is captured twice (by the converter, then by the host), so the converter's latency and frame pacing add to the stream's. The phone viewer simply receives an ordinary half-SBS desktop.
- iw3's built-in MJPEG stream and Desktop2Stereo's RTMP/MJPEG streams are alternatives to Sunshine, but they are limited to about 30 fps (iw3 browser) or 1–3 s delay (RTMP) and carry no input, so they suit films, not games.

### Gaps
- No published guide or user report for Desktop2Stereo or iw3 behind Sunshine, Apollo or Steam Link, and none for phone VR / Cardboard viewers.
- Not verified: whether Sunshine's capture of a virtual display that shows only the viewer window keeps 60 fps when the game runs on another display on the same GPU.

## 7. Price, licence, and trial/watermark limits of each

### Takeaway
The two tools that matter are free and MIT-licensed (with some optional depth models under non-commercial licences). Paid options are cheap one-off or quarterly purchases (Stream to 3D: $12.49 on Steam, $24.99 standalone, about $9 per quarter on Gumroad with a one-week trial). I found no 2D-to-3D tool that shows a tekno3d.com "Get your license" watermark; Tekno3D sells HDR conversion software with 24-hour to yearly licences.

### Cited Findings
- Desktop2Stereo: free, MIT licence, no trial limits — [README](https://github.com/lc700x/desktop2stereo)
- iw3 / nunif: MIT licence; several optional model weights are CC-BY-NC-4.0 (Depth Anything V2 Base/Large, Video Depth Anything Base/Large and others) and must be downloaded by the user; the default Small models are bundled — [iw3 README](https://github.com/nagadomi/nunif/blob/master/iw3/README.md)
- Stream to 3D on Steam: $12.49 — [Steam page](https://store.steampowered.com/app/2494510/)
- Stream to 3D Standalone on itch.io: from $24.99, one-off, one licence for up to three computers; needs internet for licence checks — [itch.io page](https://iwantaholodeck.itch.io/stream-to-3d-standalone)
- [snippet] Stream to 3D on Gumroad: Real-Time tier $9 every 3 months, Complete tier $11 every 3 months, one-week introductory trial — [Gumroad Real-Time](https://iwantaholodeck.gumroad.com/l/wsjng), [Gumroad Complete](https://iwantaholodeck.gumroad.com/l/wnclr)
- StereoLift Live: free early access, no daily viewing limit — [Product Hunt](https://www.producthunt.com/posts/stereolift-live)
- Owl3D (offline): free tier converts the first minute of each file at up to 1080p; Plus up to 4K; Pro up to 8K and the only tier allowing commercial use; StereoGen V2 needs an RTX 30-series or newer with 12 GB VRAM — [owl3d.com](https://www.owl3d.com/)
- Owl3D lifetime licence was $139 according to a forum user (older post, version 1.4.2) [user anecdote] — [Blu-ray forum](https://forum.blu-ray.com/showthread.php?p=21903767)
- VisionDepth3D (offline): "name your own price", free for personal non-commercial use, not open source in the usual sense; a user says unlicensed use is limited to a 3-minute preview — [itch.io page](https://visiondepth3d.itch.io/visiondepth3d)
- VITURE Immersive 3D: free, for VITURE glasses owners — [VITURE blog](https://www.viture.com/en-US/blog/a-worlds-first-turn-2d-into-magical-3d-in-real-time)
- XREAL Real 3D: a free firmware feature of XREAL 1S / One / One Pro glasses — [Road to VR](https://roadtovr.com/xreal-ar-glasses-real-time-3d-conversion)
- Tekno3D (HDR software, not 3D): VESAI 24-hour licence $9.99; Creator $29.99/month; Professional $59.99/month (listed as reduced from $79.99); yearly $299.99–$649.99; no free trial listed in the shop — [tekno3d.com/shop](https://tekno3d.com/shop/)
- Pling3D and Robbins 3D Viewer: price not stated in the pages read — [Pling3D blog](https://esqueezynissy.blogspot.com/2026/02/pling3d-what-is-it-pling3d-is-advanced.html), [itch.io page](https://robbins3d.itch.io/robbins3dviewer)

### Inferences
- Cost is not a deciding factor: the best-fitting tools are free. The CC-BY-NC model weights only matter for commercial use.
- If a tekno3d.com watermark appeared during a trial, it most plausibly came from Tekno3D's HDR converter rather than from a stereoscopic tool.

### Gaps
- Whether Tekno3D has an unlisted or discontinued real-time 2D-to-3D product: nothing on its home, shop, features or about pages, its YouTube channel, or in web search supports it.
- Stream to 3D's Gumroad terms were read only from search snippets; the Gumroad page returned no body text.
- Pling3D's price and licence.

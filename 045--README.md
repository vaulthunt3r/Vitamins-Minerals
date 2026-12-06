# Vitamins & Minerals video presentation

Animated presentation of the public Android build 0.24.1, assembled from its actual emulator screenshots.

- Output: MP4, H.264, 1920 × 1080, 30 fps, 66 seconds.
- English headings and app screens; Russian captions are burned into the picture.
- No audio stream, narration, music or external media.
- Eight scenes cover the reference, food portions, symptom links, pharmacy examples, settings and offline access.

## Edit and render

Change the copy and timing in `storyboard.json`; change the drawing and transitions in `render.mjs`. Screenshot files are included in `assets/`.

Requirements: Node.js with `@napi-rs/canvas`, FFmpeg on PATH, and Arial regular/bold fonts. On Windows the renderer uses `C:/Windows/Fonts`. Set `VIDEO_FONT_DIR` to a folder containing `arial.ttf` and `arialbd.ttf` for another font location. `CANVAS_MODULE_PATH` can point to an existing `@napi-rs/canvas` installation, and `FFMPEG_PATH` can identify a specific FFmpeg executable.

```powershell
node render.mjs --preview
node render.mjs
```

Files are written to the parent directory. Preview mode creates a still for each scene, a contact sheet, a poster and a text-layout report. Both modes regenerate `subtitles-ru.srt` from the same timing data used for the video.

## Source material

The screenshots come from the public 0.24.1 offline emulator run `public-92a4c98602eb`, including its restored Magnerot card check. Content counts are based on the bundled public data: 29 nutrients, 131 foods, 59 symptom entries, 45 pharmacy examples and five country filters. Android compatibility and the absence of requested permissions are recorded in the public Android manifest.

The food example reproduces the captured result for 50.5 g of raspberries: approximately 13.231 mg of vitamin C. It illustrates the application's calculation from average USDA values. Pharmacy screenshots are dated reference examples, not statements about current stock. This presentation does not claim that a release has been published or supply a download URL.

Structure, typography and final visual review followed the Presentations skill. The output format is the requested video; this project does not contain a slide deck.

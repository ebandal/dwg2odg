// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import io.dwg.api.DwgReader;
import io.dwg.render.DocumentDrawing;
import io.dwg.render.Renderer;
import io.dwg.render.model.Drawing;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Converts a DWG file to SVG in this JVM with jDwgParser (bundled in the extension, same build).
 * Black lines on a white background, so the drawing shows on a LibreOffice page as it is.
 * Reading is bounded by a memory and a time limit; a failure becomes an error message,
 * never a crash of LibreOffice.
 */
public final class DwgSvgConverter {
    /** Dots per inch when the drawing has a paper size (as the jDwgParser command line does). */
    static final int PAPER_DPI = 300;
    /** Longer side in SVG units when the drawing has no paper size. */
    static final int DEFAULT_IMAGE_SIZE = 2000;

    public static final class Result {
        public final boolean ok;
        public final Path svgPath;
        public final long elapsedMs;
        public final int entities;
        public final int decoded;
        public final int failedToDecode;
        public final String error;

        Result(boolean ok, Path svgPath, long elapsedMs, int entities, int decoded, int failedToDecode, String error) {
            this.ok = ok;
            this.svgPath = svgPath;
            this.elapsedMs = elapsedMs;
            this.entities = entities;
            this.decoded = decoded;
            this.failedToDecode = failedToDecode;
            this.error = error;
        }

        static Result failed(Path svgPath, long elapsedMs, String error) {
            return new Result(false, svgPath, elapsedMs, 0, 0, 0, error);
        }
    }

    private final long timeoutSeconds;
    private final long maxBytes;

    /**
     * @param timeoutSeconds limit for reading and drawing one file
     * @param maxBytes memory the reader may use for one file's sections; 0 means half of this JVM's maximum heap
     */
    public DwgSvgConverter(long timeoutSeconds, long maxBytes) {
        this.timeoutSeconds = timeoutSeconds <= 0 ? 300 : timeoutSeconds;
        this.maxBytes = maxBytes > 0 ? maxBytes : Runtime.getRuntime().maxMemory() / 2;
    }

    public Result convertToSvg(final Path dwgPath, final Path outSvgPath) {
        final long start = System.currentTimeMillis();
        if (dwgPath == null || !Files.exists(dwgPath)) {
            return Result.failed(outSvgPath, 0, "DWG 파일을 찾을 수 없습니다: " + dwgPath);
        }
        ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "dwg2odg-convert");
            t.setDaemon(true);
            return t;
        });
        try {
            Future<Result> future = worker.submit(new Callable<Result>() {
                @Override
                public Result call() throws Exception {
                    return convertNow(dwgPath, outSvgPath, start);
                }
            });
            try {
                return future.get(timeoutSeconds + 10, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                future.cancel(true);
                return Result.failed(outSvgPath, elapsed(start),
                        "DWG->SVG 변환 시간이 초과되었습니다(" + timeoutSeconds + "초). 큰 도면은 시간이 더 걸릴 수 있습니다.");
            } catch (InterruptedException e) {
                future.cancel(true);
                Thread.currentThread().interrupt();
                return Result.failed(outSvgPath, elapsed(start), "DWG->SVG 변환이 취소되었습니다.");
            } catch (ExecutionException e) {
                return Result.failed(outSvgPath, elapsed(start), describe(e.getCause()));
            }
        } finally {
            worker.shutdownNow();
        }
    }

    private Result convertNow(Path dwgPath, Path outSvgPath, long start) throws IOException {
        DwgReader reader = DwgReader.defaultReader()
                .maxBytes(maxBytes)
                .timeout(Duration.ofSeconds(timeoutSeconds));
        // the objects go straight into the drawing as they are read: the document is not kept
        DocumentDrawing.Builder builder = new DocumentDrawing.Builder().keepObjects(false);
        reader.stream(dwgPath, builder);
        Drawing drawing = builder.build();

        Renderer renderer = newRenderer(drawing);
        if (renderer.imageSizeOf(drawing) == null) {
            return new Result(false, outSvgPath, elapsed(start), drawing.entityCount, drawing.decodedCount,
                    drawing.failedCount, "도면에 그릴 수 있는 개체가 없습니다.");
        }
        String svg = renderer.renderSvg(drawing);
        Path parent = outSvgPath.getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.write(outSvgPath, svg.getBytes(StandardCharsets.UTF_8));
        return new Result(true, outSvgPath, elapsed(start), drawing.entityCount, drawing.decodedCount,
                drawing.failedCount, null);
    }

    static Renderer newRenderer(Drawing drawing) {
        Renderer renderer = new Renderer();
        renderer.background = Color.WHITE;
        renderer.foreground = Color.BLACK;
        if (drawing.paperWidth > 0 && drawing.paperHeight > 0) {
            renderer.fitWidth = (int) Math.round(drawing.paperWidth / 25.4 * PAPER_DPI);
            renderer.fitHeight = (int) Math.round(drawing.paperHeight / 25.4 * PAPER_DPI);
        } else {
            renderer.imageSize = DEFAULT_IMAGE_SIZE;
        }
        return renderer;
    }

    static String describe(Throwable t) {
        if (t instanceof OutOfMemoryError) {
            return "메모리가 부족해 도면을 열 수 없습니다. LibreOffice의 Java 메모리 설정(도구 > 옵션 > 고급)을 늘려 보세요.";
        }
        String msg = t == null ? null : t.getMessage();
        String type = t == null ? "unknown" : t.getClass().getSimpleName();
        return "DWG->SVG 변환에 실패했습니다: " + type + (msg == null || msg.isEmpty() ? "" : " - " + msg);
    }

    private static long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }
}

// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

public final class DwgProfile {
    public enum Mode { SMALL, MEDIUM, LARGE }

    private final long sizeBytes;
    private final Mode mode;
    private final String reason;

    public DwgProfile(long sizeBytes, Mode mode, String reason) {
        this.sizeBytes = sizeBytes;
        this.mode = mode;
        this.reason = reason;
    }

    public long getSizeBytes() { return sizeBytes; }
    public Mode getMode() { return mode; }
    public String getReason() { return reason; }

    public String toDisplayString() {
        long mb = Math.max(1, sizeBytes / (1024 * 1024));
        String sizeLabel = sizeBytes < 1024 * 1024 ? (sizeBytes / 1024) + "KB" : mb + "MB";
        String modeLabel = mode == Mode.LARGE ? "대용량 DWG" : (mode == Mode.MEDIUM ? "중형 DWG" : "소형 DWG");
        String tail = mode == Mode.LARGE ? " - 시간이 오래 걸릴 수 있습니다." : "";
        return modeLabel + "(" + sizeLabel + ")" + tail;
    }
}

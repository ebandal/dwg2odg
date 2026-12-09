// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import io.dwg.entities.AbstractDwgEntity;
import io.dwg.entities.DwgObject;
import io.dwg.render.DocumentDrawing;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Passes the objects of a streamed read on to the drawing builder and counts, by type, the entities
 * the renderer cannot draw (3D solids, surfaces, unknown custom entities ...), so that the user can
 * be told why a drawing came out empty or incomplete.
 */
public final class UnsupportedTally implements Consumer<DwgObject> {
    private static final Map<String, String> NAMES = new HashMap<>();
    static {
        NAMES.put("DwgSolid3d", "3D 솔리드");
        NAMES.put("DwgSurface", "서피스");
        NAMES.put("DwgRegion", "영역(Region)");
        NAMES.put("DwgBody", "바디");
        NAMES.put("DwgMesh", "메시");
        NAMES.put("DwgGenericEntity", "알 수 없는 개체");
        NAMES.put("DwgPolylineMesh", "폴리곤 메시");
        NAMES.put("DwgOle2frame", "OLE 개체");
        NAMES.put("DwgTable", "표");
        NAMES.put("DwgMLeader", "다중 지시선");
        // not drawing content by themselves: layout windows, block begin/end and sequence end markers,
        // the vertices of a polyline (counted with it), attribute definitions (shown only as ATTRIBs)
        for (String s : new String[] {"DwgViewport", "DwgBlock", "DwgBlockEnd", "DwgSeqEnd", "DwgAttdef",
                "DwgVertex2D", "DwgVertex3D", "DwgVertexMesh", "DwgVertexPface", "DwgVertexPfaceFace"}) {
            NAMES.put(s, null);
        }
    }

    private final Consumer<DwgObject> next;
    /** Whether the renderer draws an entity class, found by trying its first instance. */
    private final Map<Class<?>, Boolean> drawable = new HashMap<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    public UnsupportedTally(Consumer<DwgObject> next) {
        this.next = next;
    }

    @Override
    public void accept(DwgObject o) {
        next.accept(o);
        if (!(o instanceof AbstractDwgEntity) || ((AbstractDwgEntity) o).layerHandle() == null) return;
        Boolean d = drawable.get(o.getClass());
        if (d == null) {
            d = probe(o);
            drawable.put(o.getClass(), d);
        }
        if (!d) {
            String key = o.getClass().getSimpleName();
            if (NAMES.containsKey(key) && NAMES.get(key) == null) return;
            Integer c = counts.get(key);
            counts.put(key, c == null ? 1 : c + 1);
        }
    }

    private static boolean probe(DwgObject o) {
        try {
            DocumentDrawing.Builder b = new DocumentDrawing.Builder().keepObjects(false);
            b.accept(o);
            return b.build().decodedCount > 0;
        } catch (RuntimeException e) {
            return true;    // a drawable type whose data is broken: counted as failed by the drawing, not here
        }
    }

    /** Counts of entities that are not drawn, by type name. */
    public Map<String, Integer> counts() {
        return counts;
    }

    public int total() {
        int n = 0;
        for (int c : counts.values()) n += c;
        return n;
    }

    /** For example "3D 솔리드 15개, 서피스 1개"; empty when every entity type is drawn. */
    public String describe() {
        return describe(counts);
    }

    static String describe(Map<String, Integer> counts) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(counts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : list) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(displayName(e.getKey())).append(' ').append(e.getValue()).append("개");
        }
        return sb.toString();
    }

    static String displayName(String className) {
        String n = NAMES.get(className);
        if (n != null) return n;
        return className.startsWith("Dwg") ? className.substring(3).toUpperCase() : className;
    }
}

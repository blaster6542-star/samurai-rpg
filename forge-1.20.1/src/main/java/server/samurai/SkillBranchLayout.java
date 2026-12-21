package server.samurai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Places Samurai's branch on the layout supplied by the selected datapacks. */
final class SkillBranchLayout {
    private static final double CIRCLE = 2 * Math.PI;

    private SkillBranchLayout() {}

    static void addClassBranch(JsonObject skills, JsonObject connections, JsonObject branch, JsonObject layout) {
        var original = readPositions(skills);
        var groups = branches(skills, connections);
        var roots = groups.stream().map(group -> original.get(group.root)).toList();
        if (roots.size() < 3) throw new IllegalArgumentException("expected at least three class branches");
        var center = new Point(roots.stream().mapToDouble(Point::x).average().orElseThrow(),
            roots.stream().mapToDouble(Point::y).average().orElseThrow());
        double radius = roots.stream().mapToDouble(root -> root.minus(center).length()).average().orElseThrow();
        var ordered = new ArrayList<>(groups);
        ordered.sort(Comparator.comparingDouble(group -> original.get(group.root).minus(center).angle()));
        checkRing(ordered, original, center, radius);

        String anchor = layout.get("class_after").getAsString();
        int insertion = 0;
        for (int i = 0; i < ordered.size(); i++) {
            if (body(skills, ordered.get(i).root).get("definition").getAsString().equals(anchor)) {
                insertion = i + 1;
                break;
            }
        }
        if (insertion == 0) throw new IllegalArgumentException("class anchor not found: " + anchor);
        var offsets = classOffsets(layout, radius, branch.keySet());
        var fixed = new LinkedHashMap<>(original);
        for (var group : ordered) group.nodes.forEach(fixed::remove);
        var samurai = new Branch(null, List.copyOf(branch.keySet()));
        double start = original.get(ordered.get(0).root).minus(center).angle();
        ordered.add(insertion, samurai);
        double spacing = spacing(layout, "class_spacing");

        for (int step = 0; step <= 80; step++) {
            var occupied = new ArrayList<>(fixed.values());
            var placement = new LinkedHashMap<String, Point>();
            boolean fits = true;
            for (int i = 0; i < ordered.size(); i++) {
                var group = ordered.get(i);
                double angle = start + i * CIRCLE / ordered.size();
                var target = center.plus(new Point(radius + step * 8, 0).rotate(angle));
                var positions = new ArrayList<Point>();
                var root = original.get(group.root);
                double rotation = group == samurai ? angle : angle - root.minus(center).angle();
                for (var id : group.nodes) {
                    var offset = group == samurai ? offsets.get(id) : original.get(id).minus(root);
                    var point = target.plus(offset.rotate(rotation)).rounded();
                    if (!clear(point, occupied, spacing)) {
                        fits = false;
                        break;
                    }
                    positions.add(point);
                    placement.put(id, point);
                }
                if (!fits) break;
                occupied.addAll(positions);
            }
            if (fits) {
                placement.forEach((id, point) -> setPosition(body(branch.has(id) ? branch : skills, id), point));
                return;
            }
        }
        throw new IllegalArgumentException("no room on the class ring");
    }

    static void addWeaponBranch(JsonObject skills, JsonObject branch, JsonObject layout) {
        var occupied = readPositions(skills);
        String near = layout.get("weapon_near").getAsString();
        var anchor = skills.entrySet().stream()
            .filter(entry -> entry.getValue().getAsJsonObject().get("definition").getAsString().equals(near))
            .map(entry -> occupied.get(entry.getKey()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("weapon anchor not found: " + near));
        var rows = occupied.values().stream().map(Point::y).distinct().sorted().toList();
        double rowHeight = Double.POSITIVE_INFINITY;
        for (int i = 1; i < rows.size(); i++) {
            double gap = rows.get(i) - rows.get(i - 1);
            if (gap >= 8) rowHeight = Math.min(rowHeight, gap);
        }
        if (!Double.isFinite(rowHeight)) throw new IllegalArgumentException("unable to read the weapon grid");
        double columnWidth = rowHeight / Math.sqrt(3);
        var offsets = readOffsets(layout.getAsJsonObject("weapon_offsets"), branch.keySet());
        var root = offsets.get("samurai_rpg:tree_katana");
        double spacing = spacing(layout, "weapon_spacing");
        double scale = rowHeight / 32;
        var candidates = new ArrayList<Point>();
        for (int row = -18; row <= 18; row++) {
            for (int col = -24; col <= 24; col++) {
                if ((row + col) % 2 == 0) candidates.add(new Point(col * columnWidth, row * rowHeight));
            }
        }
        candidates.sort(Comparator.comparingDouble(Point::squaredLength));
        for (var candidate : candidates) {
            var placed = new LinkedHashMap<String, Point>();
            for (var entry : offsets.entrySet()) {
                var point = anchor.plus(candidate).plus(entry.getValue().minus(root).scale(scale)).rounded();
                if (!clear(point, occupied.values(), spacing)) break;
                placed.put(entry.getKey(), point);
            }
            if (placed.size() == offsets.size()) {
                placed.forEach((id, point) -> setPosition(body(branch, id), point));
                return;
            }
        }
        throw new IllegalArgumentException("no room on the weapon grid");
    }

    private static Map<String, Point> classOffsets(JsonObject layout, double radius, Set<String> ids) {
        JsonObject chosen = null;
        double distance = Double.POSITIVE_INFINITY;
        for (var item : layout.getAsJsonArray("class_layouts")) {
            var candidate = item.getAsJsonObject();
            double difference = Math.abs(candidate.get("reference_radius").getAsDouble() - radius);
            if (difference < distance) {
                chosen = candidate.getAsJsonObject("offsets");
                distance = difference;
            }
        }
        if (chosen == null) throw new IllegalArgumentException("no class layout for the ring");
        return readOffsets(chosen, ids);
    }

    private static Map<String, Point> readOffsets(JsonObject layout, Set<String> ids) {
        var offsets = new LinkedHashMap<String, Point>();
        for (var id : ids) {
            var pair = layout.getAsJsonArray(id);
            offsets.put(id, finite(pair.get(0).getAsDouble(), pair.get(1).getAsDouble()));
        }
        return offsets;
    }

    private static void checkRing(List<Branch> branches, Map<String, Point> points, Point center, double radius) {
        double arc = CIRCLE / branches.size();
        if (radius < 8 || !Double.isFinite(radius)) throw new IllegalArgumentException("invalid class ring radius");
        for (int i = 0; i < branches.size(); i++) {
            var root = points.get(branches.get(i).root).minus(center);
            var next = points.get(branches.get((i + 1) % branches.size()).root).minus(center);
            double angle = (next.angle() - root.angle() + CIRCLE) % CIRCLE;
            if (Math.abs(root.length() - radius) > Math.max(3, radius * 0.05) || Math.abs(angle - arc) > arc * 0.2) {
                throw new IllegalArgumentException("class roots do not form a regular ring");
            }
        }
    }

    private static List<Branch> branches(JsonObject skills, JsonObject connections) {
        var adjacent = new HashMap<String, Set<String>>();
        for (var id : skills.keySet()) adjacent.put(id, new HashSet<>());
        var normal = connections.getAsJsonObject("normal");
        if (normal != null) {
            for (var pairs : normal.entrySet()) {
                for (var edge : pairs.getValue().getAsJsonArray()) {
                    JsonArray pair = edge.getAsJsonArray();
                    var a = pair.get(0).getAsString();
                    var b = pair.get(1).getAsString();
                    if (adjacent.containsKey(a) && adjacent.containsKey(b)) {
                        adjacent.get(a).add(b);
                        adjacent.get(b).add(a);
                    }
                }
            }
        }
        var seen = new HashSet<String>();
        var branches = new ArrayList<Branch>();
        for (var id : skills.keySet()) {
            if (!seen.add(id)) continue;
            var queue = new ArrayDeque<String>();
            var nodes = new ArrayList<String>();
            String root = null;
            queue.add(id);
            while (!queue.isEmpty()) {
                var next = queue.remove();
                nodes.add(next);
                var node = body(skills, next);
                if (node.has("root") && node.get("root").getAsBoolean()) {
                    if (root != null) throw new IllegalArgumentException("multiple roots in one class branch");
                    root = next;
                }
                for (var neighbor : adjacent.get(next)) {
                    if (seen.add(neighbor)) queue.add(neighbor);
                }
            }
            if (root != null) branches.add(new Branch(root, nodes));
        }
        return branches;
    }

    private static Map<String, Point> readPositions(JsonObject skills) {
        var positions = new LinkedHashMap<String, Point>();
        for (var id : skills.keySet()) {
            var node = body(skills, id);
            positions.put(id, finite(node.get("x").getAsDouble(), node.get("y").getAsDouble()));
        }
        return positions;
    }

    private static double spacing(JsonObject layout, String key) {
        double value = layout.get(key).getAsDouble();
        if (!Double.isFinite(value) || value < 8 || value > 100) throw new IllegalArgumentException("invalid " + key);
        return value;
    }

    private static Point finite(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || Math.abs(x) > 50_000 || Math.abs(y) > 50_000) {
            throw new IllegalArgumentException("invalid skill position");
        }
        return new Point(x, y);
    }

    private static boolean clear(Point point, Iterable<Point> occupied, double min) {
        for (var placed : occupied) {
            if (point.minus(placed).squaredLength() < min * min) return false;
        }
        return true;
    }

    private static JsonObject body(JsonObject skills, String id) {
        return skills.getAsJsonObject(id);
    }

    private static void setPosition(JsonObject node, Point point) {
        node.addProperty("x", (int) point.x);
        node.addProperty("y", (int) point.y);
    }

    private record Branch(String root, List<String> nodes) {}

    private record Point(double x, double y) {
        Point plus(Point value) { return new Point(x + value.x, y + value.y); }
        Point minus(Point value) { return new Point(x - value.x, y - value.y); }
        Point scale(double scale) { return new Point(x * scale, y * scale); }
        Point rounded() { return new Point(Math.round(x), Math.round(y)); }
        double squaredLength() { return x * x + y * y; }
        double length() { return Math.sqrt(squaredLength()); }
        double angle() { return Math.atan2(y, x); }
        Point rotate(double angle) {
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            return new Point(x * cos - y * sin, x * sin + y * cos);
        }
    }
}

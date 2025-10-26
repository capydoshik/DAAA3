import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import com.google.gson.Gson;

public class MSTAssignment {

    static class Edge {
        String from, to;
        double weight;
        public Edge() {}
        public Edge(String f, String t, double w) { from = f; to = t; weight = w; }
        public String toString() { return String.format("(%s-%s: %.2f)", from, to, weight); }
    }

    static class GraphData {
        int id;
        List<String> nodes;
        List<Edge> edges;
    }

    static class GraphFile {
        List<GraphData> graphs;
    }

    static class UnionFind {
        Map<String, String> parent = new HashMap<>();
        Map<String, Integer> rank = new HashMap<>();
        long finds = 0;
        long unions = 0;
        public UnionFind(Collection<String> elems) {
            for (String e : elems) {
                parent.put(e, e);
                rank.put(e, 0);
            }
        }
        public String find(String x) {
            finds++;
            if (!parent.get(x).equals(x))
                parent.put(x, find(parent.get(x)));
            return parent.get(x);
        }
        public boolean union(String a, String b) {
            unions++;
            String ra = find(a), rb = find(b);
            if (ra.equals(rb)) return false;
            int rka = rank.get(ra), rkb = rank.get(rb);
            if (rka < rkb) parent.put(ra, rb);
            else if (rka > rkb) parent.put(rb, ra);
            else { parent.put(rb, ra); rank.put(ra, rka + 1); }
            return true;
        }
    }

    static class PrimResult {
        List<Edge> mst = new ArrayList<>();
        double totalCost = 0;
        long heapPush = 0, heapPop = 0, relaxations = 0, comparisons = 0, visitedChecks = 0, timeMs = 0;
    }

    static class KruskalResult {
        List<Edge> mst = new ArrayList<>();
        double totalCost = 0;
        long sortComparisons = 0, unionOps = 0, findOps = 0, timeMs = 0;
    }

    static PrimResult prim(List<String> nodes, List<Edge> edges, String start) {
        PrimResult res = new PrimResult();
        Map<String, List<Edge>> adj = new HashMap<>();
        for (String n : nodes) adj.put(n, new ArrayList<>());
        for (Edge e : edges) {
            adj.get(e.from).add(e);
            adj.get(e.to).add(new Edge(e.to, e.from, e.weight));
        }
        Set<String> visited = new HashSet<>();
        if (start == null && !nodes.isEmpty()) start = nodes.get(0);

        class Item { double w; String from, to; Item(double w,String f,String t){this.w=w;this.from=f;this.to=t;} }
        AtomicLong cmpCounter = new AtomicLong(0);
        PriorityQueue<Item> pq = new PriorityQueue<>((a,b)->{
            cmpCounter.incrementAndGet();
            return Double.compare(a.w,b.w);
        });

        visited.add(start);
        for (Edge e : adj.get(start)) {
            pq.add(new Item(e.weight, start, e.to));
            res.heapPush++;
        }

        long t0 = System.nanoTime();
        while (!pq.isEmpty() && visited.size() < nodes.size()) {
            res.heapPop++;
            Item cur = pq.poll();
            if (visited.contains(cur.to)) { res.visitedChecks++; continue; }
            visited.add(cur.to);
            res.mst.add(new Edge(cur.from, cur.to, cur.w));
            res.totalCost += cur.w;
            res.relaxations++;
            for (Edge e : adj.get(cur.to)) {
                res.comparisons++;
                if (!visited.contains(e.to)) {
                    pq.add(new Item(e.weight, cur.to, e.to));
                    res.heapPush++;
                }
            }
        }
        long t1 = System.nanoTime();
        res.comparisons += cmpCounter.get();
        res.timeMs = (t1 - t0)/1_000_000;
        return res;
    }

    static KruskalResult kruskal(List<String> nodes, List<Edge> edges) {
        KruskalResult res = new KruskalResult();
        List<Edge> sorted = new ArrayList<>(edges);
        AtomicLong cmp = new AtomicLong(0);
        sorted.sort((a,b)->{
            cmp.incrementAndGet();
            return Double.compare(a.weight, b.weight);
        });
        long t0 = System.nanoTime();
        UnionFind uf = new UnionFind(nodes);
        for (Edge e : sorted) {
            String ra = uf.find(e.from);
            String rb = uf.find(e.to);
            if (!ra.equals(rb)) {
                uf.union(ra, rb);
                res.mst.add(e);
                res.totalCost += e.weight;
            }
            if (res.mst.size() == nodes.size()-1) break;
        }
        long t1 = System.nanoTime();
        res.sortComparisons = cmp.get();
        res.unionOps = uf.unions;
        res.findOps = uf.finds;
        res.timeMs = (t1 - t0)/1_000_000;
        return res;
    }

    static void printPrim(PrimResult r) {
        System.out.println("Prim's MST edges: " + r.mst);
        System.out.printf("Total cost: %.2f | Time: %d ms%n", r.totalCost, r.timeMs);
        System.out.printf("Heap pushes: %d | Pops: %d | Relaxations: %d | Comparisons: %d%n%n",
                r.heapPush, r.heapPop, r.relaxations, r.comparisons);
    }

    static void printKruskal(KruskalResult r) {
        System.out.println("Kruskal's MST edges: " + r.mst);
        System.out.printf("Total cost: %.2f | Time: %d ms%n", r.totalCost, r.timeMs);
        System.out.printf("Sort comparisons: %d | Unions: %d | Finds: %d%n%n",
                r.sortComparisons, r.unionOps, r.findOps);
    }

    public static void main(String[] args) {
        String filename = "src/test/graphs.json";
        if (args.length > 0) filename = args[0];
        try {
            Gson gson = new Gson();
            GraphFile gf;
            try (FileReader fr = new FileReader(filename)) {
                gf = gson.fromJson(fr, GraphFile.class);
            }

            for (GraphData g : gf.graphs) {
                System.out.println("============================================");
                System.out.println("Graph ID: " + g.id);
                System.out.println("Nodes: " + g.nodes);
                System.out.println("Edges: " + g.edges.size());
                System.out.println("--------------------------------------------");

                PrimResult p = prim(g.nodes, g.edges, null);
                KruskalResult k = kruskal(g.nodes, g.edges);

                printPrim(p);
                printKruskal(k);

                if (Math.abs(p.totalCost - k.totalCost) < 1e-6)
                    System.out.println("MST total costs are identical.\n");
                else
                    System.out.println("MST total costs differ!\n");
            }

        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
        }
    }
}

package ru.bytewizard.industrialvacuum;

import java.util.*;
import java.util.function.Function;

public final class OutletGraphCheck {
    record Node(int x,int y,int z) {}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        var a=new Node(0,-90,0);var b=new Node(5,-70,0);var c=new Node(10,-70,0);
        var edges=new HashMap<Node,Node>();edges.put(a,b);edges.put(b,c);
        var graph=new OutletGraph<Node,Node>(256);
        int[] calls={0};Function<Node,Node> discover=n->{calls[0]++;return edges.get(n);};
        check(graph.decide(a,discover,Function.identity()).route().equals(b),"uphill");
        check(graph.decide(b,discover,Function.identity()).route().equals(c),"horizontal");
        check(graph.decide(c,discover,Function.identity()).state()==OutletGraph.State.NO_ROUTE,"terminal");
        check(calls[0]==3,"cached entire chain");
        edges.put(c,a);
        check(graph.decide(c,discover,Function.identity()).state()==OutletGraph.State.NO_ROUTE,"same epoch frozen");
        graph=new OutletGraph<>(256);
        for(var n:List.of(a,b,c))check(graph.decide(n,discover,Function.identity()).state()==OutletGraph.State.CYCLE,"three-node cycle");
        edges.clear();edges.put(a,b);edges.put(b,c);edges.put(c,b);
        graph=new OutletGraph<>(256);
        check(graph.decide(a,discover,Function.identity()).state()==OutletGraph.State.CYCLE,"upstream of cycle");
        edges.clear();edges.put(a,a);graph=new OutletGraph<>(256);
        check(graph.decide(a,discover,Function.identity()).state()==OutletGraph.State.CYCLE,"self loop");
        edges.clear();edges.put(a,b);edges.put(b,c);graph=new OutletGraph<>(1);
        check(graph.decide(a,discover,Function.identity()).state()==OutletGraph.State.LIMIT,"bounded fail closed");
        edges.clear();edges.put(c,a);graph=new OutletGraph<>(256);
        check(graph.decide(c,discover,Function.identity()).route().equals(a),"downhill after topology repair");
        // Independent oracle, random functional graphs and shuffled query order.
        Random random=new Random(42);
        for(int run=0;run<1000;run++){
            Map<Integer,Integer> map=new HashMap<>();List<Integer> order=new ArrayList<>();
            for(int i=0;i<64;i++){order.add(i);if(random.nextInt(5)!=0)map.put(i,random.nextInt(64));}
            Collections.shuffle(order,random);var g=new OutletGraph<Integer,Integer>(256);
            for(int start:order){
                Set<Integer> seen=new HashSet<>();Integer end=start;
                while(end!=null&&seen.add(end))end=map.get(end);
                var expected=end!=null?OutletGraph.State.CYCLE:map.containsKey(start)?OutletGraph.State.READY:OutletGraph.State.NO_ROUTE;
                var actual=g.decide(start,map::get,Function.identity());
                check(actual.state()==expected,"random graph state");
                check(Objects.equals(actual.route(),expected==OutletGraph.State.READY?map.get(start):null),"random graph route");
            }
        }
        System.out.println("PASS: uphill, horizontal, downhill, cycles, cache epochs, bounds and 64000 randomized route decisions");
    }
}

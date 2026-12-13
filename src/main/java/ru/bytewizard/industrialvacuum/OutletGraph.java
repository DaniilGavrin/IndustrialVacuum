package ru.bytewizard.industrialvacuum;

import java.util.*;
import java.util.function.Function;

/** One immutable-by-discovery routing epoch. Each node has at most one
 * outgoing edge. Cache even absent edges so all transfers see one graph. */
final class OutletGraph<N,R> {
    enum State { READY, NO_ROUTE, CYCLE, LIMIT }
    record Decision<R>(State state,R route) {}
    private final Map<N,Optional<R>> edges=new HashMap<>();
    private final Map<N,Decision<R>> decisions=new HashMap<>();
    private final int limit;
    OutletGraph(int limit){if(limit<1)throw new IllegalArgumentException();this.limit=limit;}

    Decision<R> decide(N source,Function<N,R> discover,Function<R,N> target){
        Decision<R> known=decisions.get(source);
        if(known!=null)return known;
        Map<N,R> path=new LinkedHashMap<>();
        N node=source;
        State result;
        while(true){
            known=decisions.get(node);
            if(known!=null){result=known.state();break;}
            if(path.containsKey(node)){result=State.CYCLE;break;}
            if(path.size()>=limit){
                // Do not approve a chain that could not be checked completely.
                Decision<R> blocked=new Decision<>(State.LIMIT,null);
                decisions.put(source,blocked);return blocked;
            }
            R edge=edges.computeIfAbsent(node,n->Optional.ofNullable(discover.apply(n))).orElse(null);
            if(edge==null){
                decisions.put(node,new Decision<>(State.NO_ROUTE,null));
                result=State.NO_ROUTE;break;
            }
            path.put(node,edge);
            node=Objects.requireNonNull(target.apply(edge));
        }
        boolean safe=result==State.READY||result==State.NO_ROUTE;
        for(var entry:path.entrySet()){
            decisions.put(entry.getKey(),safe?new Decision<>(State.READY,entry.getValue()):new Decision<>(result,null));
        }
        return decisions.get(source);
    }
}

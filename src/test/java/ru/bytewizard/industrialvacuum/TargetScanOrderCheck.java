package ru.bytewizard.industrialvacuum;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class TargetScanOrderCheck {
    private static TargetScanOrder.Candidate<Integer> c(int id,double dist,int count){
        return new TargetScanOrder.Candidate<>(id,dist,count,id);
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        var order=new TargetScanOrder<Integer>();
        var batch=order.begin(List.of(c(10,25,1),c(20,36,64),c(30,4,1),c(40,100,1)));
        check(batch.next()==30,"nearest");
        check(batch.next()==20,"large stack");
        check(batch.next()==10,"next priority");
        check(batch.next()==40,"fair fallback");
        check(batch.next()==null,"exhaustion");
        // New batches every tick, budget one, near targets constantly present.
        var fair=new TargetScanOrder<Integer>();
        Set<Integer> seen=new HashSet<>();
        for(int i=0;i<40;i++){
            var tick=fair.begin(List.of(c(1,1,1),c(2,100,1),c(3,200,1),c(4,300,1)));
            seen.add(tick.next());
        }
        check(seen.equals(Set.of(1,2,3,4)),"fair cursor survives tick/budget boundaries");
        check(fair.begin(List.of()).next()==null,"empty batch");
        Random rng=new Random(42);
        var randomOrder=new TargetScanOrder<Integer>();
        for(int i=0;i<2000;i++){
            int n=rng.nextInt(721);
            List<TargetScanOrder.Candidate<Integer>> entries=new ArrayList<>();
            for(int j=0;j<n;j++)entries.add(c(j,rng.nextDouble()*4000,1+rng.nextInt(64)));
            var scan=randomOrder.begin(entries);
            Set<Integer> unique=new HashSet<>();
            int budget=rng.nextInt(385);
            for(int j=0;j<budget;j++){
                Integer id=scan.next();
                if(id==null)break;
                check(id>=0&&id<n&&unique.add(id),"invalid or duplicate candidate");
            }
            check(unique.size()==Math.min(n,budget),"budget/exhaustion");
        }
        System.out.println("TargetScanOrderCheck passed (priority, fairness, 2000 randomized batches)");
    }
}

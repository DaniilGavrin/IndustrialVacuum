package ru.bytewizard.industrialvacuum;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Prioritize nearby/large stacks while reserving every fourth actual attempt for
 * a persistent round-robin cursor. Independent of Minecraft for regression tests. */
final class TargetScanOrder<T> {
    record Candidate<T>(int id,double distanceSquared,int count,T value){
        double score(){return distanceSquared/Math.sqrt(Math.max(1,count));}
    }
    private long fairCursor=Long.MIN_VALUE;
    private int phase;

    Batch begin(List<Candidate<T>> candidates){return new Batch(candidates);}

    final class Batch {
        private final List<Candidate<T>> priority,fair;
        private final Set<Integer> selected=new HashSet<>();
        private int priorityIndex,fairIndex,fairRemaining;

        Batch(List<Candidate<T>> candidates){
            priority=new ArrayList<>(candidates);
            priority.sort(Comparator.comparingDouble(Candidate<T>::score).thenComparingInt(Candidate<T>::id));
            fair=new ArrayList<>(candidates);
            fair.sort(Comparator.comparingInt(Candidate<T>::id));
            while(fairIndex<fair.size()&&fair.get(fairIndex).id()<=fairCursor)fairIndex++;
            if(fairIndex==fair.size())fairIndex=0;
            fairRemaining=fair.size();
        }

        T next(){
            Candidate<T> candidate=null;
            boolean fairTurn=phase==3;
            if(fairTurn){
                while(fairRemaining>0){
                    Candidate<T> c=fair.get(fairIndex);
                    fairIndex=(fairIndex+1)%fair.size();
                    fairRemaining--;
                    if(!selected.contains(c.id())){candidate=c;break;}
                }
            }
            if(candidate==null){
                while(priorityIndex<priority.size()){
                    Candidate<T> c=priority.get(priorityIndex++);
                    if(!selected.contains(c.id())){candidate=c;break;}
                }
            }
            if(candidate==null)return null;
            selected.add(candidate.id());
            if(fairTurn)fairCursor=candidate.id();
            phase=(phase+1)&3;
            return candidate.value();
        }
    }
}

package ru.bytewizard.industrialvacuum;

import java.util.Arrays;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;

/** Server-thread-only bulk inventory. Keys are private normalized identities.
 * All insertion paths share capacity and slot accounting. */
final class BarnStorage<T> {
    private final Object[] keys;
    private final int[] amounts;
    private final BiPredicate<T,T> same;
    private final UnaryOperator<T> normalize;
    private int total;

    BarnStorage(int slots,BiPredicate<T,T> same,UnaryOperator<T> normalize){
        keys=new Object[slots];amounts=new int[slots];this.same=same;this.normalize=normalize;
    }
    int slots(){return amounts.length;}
    boolean valid(int slot){return slot>=0&&slot<slots();}
    @SuppressWarnings("unchecked")
    T key(int slot){return valid(slot)?(T)keys[slot]:null;}
    int amount(int slot){return valid(slot)?amounts[slot]:0;}
    int total(){return total;}
    int find(T key){
        if(key==null)return -1;
        int free=-1;
        for(int i=0;i<slots();i++){
            if(amounts[i]==0){if(free<0)free=i;}
            else if(same.test(key(i),key))return i;
        }
        return free;
    }
    int room(T key,int count,int capacity){
        return count<=0||find(key)<0?0:Math.min(count,Math.max(0,capacity-total));
    }
    int receive(T key,int count,int capacity,boolean simulate){
        return insert(find(key),key,count,capacity,simulate);
    }
    int insert(int slot,T key,int count,int capacity,boolean simulate){
        if(!valid(slot)||key==null||count<=0)return 0;
        if(amounts[slot]>0){
            if(!same.test(key(slot),key))return 0;
        }else{
            // A type already stored in another slot must not consume a new identity slot.
            int existing=find(key);
            if(existing>=0&&amounts[existing]>0)return 0;
        }
        int n=Math.min(count,Math.max(0,capacity-total));
        if(n>0&&!simulate){
            if(amounts[slot]==0)keys[slot]=normalize.apply(key);
            amounts[slot]+=n;total+=n;
        }
        return n;
    }
    int remove(int slot,int count,boolean simulate){
        if(!valid(slot)||count<=0)return 0;
        int n=Math.min(count,amounts[slot]);
        if(n>0&&!simulate){
            amounts[slot]-=n;total-=n;
            if(amounts[slot]==0)keys[slot]=null;
        }
        return n;
    }
    /** Both inventories are owned by the same server thread; no world callbacks
     * occur between the destination credit and source debit. */
    int moveTo(int slot,BarnStorage<T> destination,int budget,int destinationCapacity){
        if(destination==this||budget<=0||amount(slot)==0)return 0;
        int n=destination.receive(key(slot),Math.min(budget,amount(slot)),destinationCapacity,false);
        remove(slot,n,false);
        return n;
    }
    boolean restore(int slot,T key,int count){
        if(!valid(slot)||key==null||count<=0||amounts[slot]!=0||count>Integer.MAX_VALUE-total)return false;
        keys[slot]=normalize.apply(key);amounts[slot]=count;total+=count;return true;
    }
    void clear(){Arrays.fill(keys,null);Arrays.fill(amounts,0);total=0;}
}

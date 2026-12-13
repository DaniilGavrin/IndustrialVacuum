package ru.bytewizard.industrialvacuum;

import java.util.Random;
import java.util.function.UnaryOperator;

public final class BarnStorageCheck {
    private static BarnStorage<String> barn(int slots){return new BarnStorage<>(slots,String::equals,UnaryOperator.identity());}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        var a=barn(64);var b=barn(64);
        check(a.insert(12,"hemp",80,100,true)==80&&a.total()==0&&a.key(12)==null,"simulation");
        check(a.insert(12,"hemp",80,100,false)==80,"insert arbitrary empty slot");
        check(a.insert(0,"hemp",5,100,false)==0,"duplicate slot");
        check(a.insert(12,"seed",5,100,false)==0,"wrong identity");
        check(a.receive("hemp",64,100,false)==20&&a.total()==100,"partial insert");
        check(a.receive("seed",1,100,false)==0,"full");
        check(a.remove(12,64,true)==64&&a.total()==100,"simulate extraction");
        check(b.receive("seed",90,100,false)==90,"destination preload");
        check(a.moveTo(12,b,64,100)==10&&a.total()==90&&b.total()==100,"partial native transfer");
        check(a.moveTo(12,b,64,100)==0&&a.total()==90,"full destination");
        check(b.remove(b.find("seed"),40,false)==40,"free space");
        check(a.moveTo(12,b,256,100)==40&&a.total()==50&&b.total()==100,"resume");
        check(a.moveTo(12,a,256,100)==0&&a.total()==50,"self transfer");
        var one=barn(1);one.receive("seed",1,100,false);
        check(a.moveTo(12,one,256,100)==0&&a.total()==50,"identity limit");
        check(a.remove(12,100,false)==50&&a.key(12)==null&&a.total()==0,"slot reused");
        check(a.restore(5,"old",500)&&a.total()==500,"old over-capacity save retained");
        check(a.receive("old",1,100,false)==0,"over-capacity blocks inserts");
        a.clear();check(a.total()==0&&a.key(5)==null,"clear");
        var floors=new java.util.ArrayList<BarnStorage<String>>();
        for(int i=0;i<7;i++)floors.add(barn(64));
        Random rng=new Random(42);long balance=0;
        for(int i=0;i<100000;i++){
            int f=rng.nextInt(7);var src=floors.get(f);
            int n=rng.nextInt(500)+1;
            String k="crop"+rng.nextInt(70);
            if(rng.nextBoolean())balance+=src.receive(k,n,10000,false);
            else if(f<6){int before=src.total()+floors.get(6).total();src.moveTo(rng.nextInt(64),floors.get(6),n,10000);check(before==src.total()+floors.get(6).total(),"transfer conservation");}
            else balance-=src.remove(rng.nextInt(64),n,false);
            long actual=0;
            for(var inv:floors){int sum=0;for(int slot=0;slot<64;slot++)sum+=inv.amount(slot);check(sum==inv.total()&&sum<=10000,"inventory invariant");actual+=sum;}
            check(actual==balance,"global conservation");
        }
        System.out.println("PASS: barn simulation, partial transfers, identity limits, restore and 100000 conservation operations");
    }
}

package ru.bytewizard.industrialvacuum;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class BarnMenu extends MachineMenu {
    public static final int PAGE_SIZE=32,PAGES=2;
    private static final int AMOUNTS=14,SIZE=AMOUNTS+PAGE_SIZE;
    private final BarnEntity barn;
    private final SimpleContainer preview=new SimpleContainer(PAGE_SIZE);
    private final PageState page;
    private static final class PageState {int index;}
    public BarnMenu(int id,Inventory inventory){this(id,inventory,null);}
    public BarnMenu(int id,Inventory inventory,BarnEntity barn){this(id,barn,new PageState());}
    private BarnMenu(int id,BarnEntity barn,PageState page){
        super(ModMenus.BARN.get(),id,barn,barn==null?new SimpleContainerData(SIZE):serverData(barn,page));
        this.barn=barn;this.page=page;
        for(int i=0;i<PAGE_SIZE;i++){
            int x=13+(i%8)*23,y=64+(i/8)*27;
            addSlot(new Slot(preview,i,x,y){
                @Override public boolean mayPlace(ItemStack stack){return false;}
                @Override public boolean mayPickup(Player player){return false;}
            });
        }
        refresh();
    }
    private static ContainerData serverData(BarnEntity b,PageState page){
        return new ContainerData(){
            public int getCount(){return SIZE;}
            public void set(int i,int value){}
            public int get(int i){
                if(i>=AMOUNTS&&i<SIZE)return b.amountAt(page.index*PAGE_SIZE+i-AMOUNTS);
                if(i>=4&&i<8)return word(b.collected(),i-4);
                if(i>=8&&i<12)return word(b.exported(),i-8);
                return switch(i){
                    case 0->word(b.total(),0);case 1->word(b.total(),1);
                    case 2->word(b.capacity(),0);case 3->word(b.capacity(),1);
                    case 12->b.connectedCount();case 13->page.index;
                    default->0;
                };
            }
        };
    }
    private void refresh(){
        if(barn==null)return;
        for(int i=0;i<PAGE_SIZE;i++){
            ItemStack stack=barn.viewAt(page.index*PAGE_SIZE+i);
            if(!ItemStack.matches(preview.getItem(i),stack))preview.setItem(i,stack);
        }
    }
    @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
    public int total(){return (int)readWords(0,2);}
    public int capacity(){return (int)readWords(2,2);}
    public long collected(){return readWords(4,4);}
    public long exported(){return readWords(8,4);}
    public int connected(){return data.get(12);}
    public int page(){return data.get(13);}
    public int amount(int slot){return data.get(AMOUNTS+slot)&65535;}
    @Override public boolean clickMenuButton(Player player,int id){
        if(barn==null||!stillValid(player)||id<0||id>=PAGES)return false;
        page.index=id;broadcastChanges();return true;
    }
}

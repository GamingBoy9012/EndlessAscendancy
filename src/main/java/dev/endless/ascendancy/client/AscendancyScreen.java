package dev.endless.ascendancy.client;

import dev.endless.ascendancy.EndlessAscendancy;
import dev.endless.ascendancy.core.Affixes;
import dev.endless.ascendancy.core.Classes;
import dev.endless.ascendancy.core.Mastery;
import dev.endless.ascendancy.game.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Locale;

/** Original, compact RPG hub. All values displayed here are returned by the server. */
public final class AscendancyScreen extends Screen {
    private enum Page { CHARACTER, CLASSES, SKILLS, MASTERY }
    private final int GOLD=0xFFF1CC83, TEAL=0xFF7CE3D2, LIGHT=0xFFE6EDF3, MUTED=0xFF9AAABC;
    private Page page=Page.CHARACTER;
    private int left,top,panelW,panelH,ticks,builtClass=-1;
    private boolean requested;
    private Mastery.Path path=Mastery.Path.MIGHT;
    private Mastery.Node selectedNode=Mastery.Node.SHARPENED_EDGE;
    private Button allocateButton,refundButton;
    private RpgNetwork.Snapshot previousMasteryView;

    private static final String[] STAT_LABELS={"Attack damage","Critical chance","Guard","Life leech","Experience gain","Kill recovery","Skill damage","Skill haste","Mana efficiency","Loot chance"};
    public AscendancyScreen(){super(Component.literal("Endless Ascendancy"));}
    private void request(int operation,int value){
        if(minecraft!=null&&minecraft.getConnection()!=null)PacketDistributor.sendToServer(new RpgNetwork.Action(operation,value));
    }
    @Override protected void init(){
        panelW=Math.min(424,width-12);panelH=Math.min(242,height-12);
        left=(width-panelW)/2;top=(height-panelH)/2;
        int tabW=(panelW-20)/4;
        String[] names={"Character","Classes","Skills","Mastery"};
        for(Page tab:Page.values())
            addRenderableWidget(Button.builder(Component.literal(names[tab.ordinal()]),b->change(tab))
                .bounds(left+8+tab.ordinal()*(tabW+1),top+24,tabW,19).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds(left+panelW-68,top+panelH-23,60,18).build());
        var view=RpgNetwork.view();
        builtClass=view==null?-1:view.archetype();
        int lw=Math.min(120,(panelW-22)/2);
        if(page==Page.CLASSES){
            int row=Math.max(18,Math.min(30,(panelH-82)/4));
            for(var c:Classes.Archetype.values()){
                int y=top+52+c.ordinal()*row;
                addRenderableWidget(Button.builder(Component.literal(c.title()),b->request(RpgNetwork.CHOOSE_CLASS,c.ordinal())).bounds(left+8,y,lw,row-3).build());
            }
        }else if(page==Page.SKILLS&&view!=null){
            int row=Math.max(23,Math.min(40,(panelH-82)/3));
            for(int i=0;i<view.characterClass().skills().size();i++){
                final int slot=i;
                var skill=view.characterClass().skill(i);
                addRenderableWidget(Button.builder(Component.literal((i+1)+". "+skill.name()),b->request(RpgNetwork.SELECT_SKILL,slot))
                    .bounds(left+8,top+52+i*row,lw,row-4).build());
            }
        }
        if(page==Page.MASTERY)masteryWidgets();
        if(!requested){requested=true;request(RpgNetwork.INSPECT,0);}
    }
    private void change(Page next){page=next;clearWidgets();init();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(++ticks%20==0)request(RpgNetwork.INSPECT,0);
        var view=RpgNetwork.view();
        if(view!=null&&view.archetype()!=builtClass&&page==Page.SKILLS){clearWidgets();init();}
        if(page==Page.MASTERY&&view!=previousMasteryView)refreshMasteryWidgets(view);
    }
    private void text(GuiGraphics g,String s,int x,int y,int color){g.drawString(font,s,x,y,color,false);}
    private void line(GuiGraphics g,int x,int y,int w){g.fill(x,y,x+w,y+1,0xFF344558);}
    private void clipped(GuiGraphics g,String s,int x,int y,int w,int color){
        text(g,font.plainSubstrByWidth(s,Math.max(0,w)),x,y,color);
    }
    private int wrap(GuiGraphics g,String s,int x,int y,int w,int color,int maxLines){
        var lines=font.split(Component.literal(s),Math.max(20,w));
        for(int i=0;i<Math.min(maxLines,lines.size());i++){
            g.drawString(font,lines.get(i),x,y+i*11,color,false);
        }
        return y+Math.min(maxLines,lines.size())*11;
    }
    private String compact(long n){
        if(n<100000)return Long.toString(n);
        if(n<1000000)return String.format(Locale.ROOT,"%.1fk",n/1000.0);
        if(n<1000000000)return String.format(Locale.ROOT,"%.1fm",n/1000000.0);
        return String.format(Locale.ROOT,"%.2fb",n/1000000000.0);
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta){
        g.fill(0,0,width,height,0x99080B10);
        g.fill(left-1,top-1,left+panelW+1,top+panelH+1,0xFF526478);
        g.fill(left,top,left+panelW,top+panelH,0xFF111A25);
        g.fill(left,top,left+panelW,top+20,0xFF1B2A3A);
        g.fill(left,top,left+3,top+20,TEAL);
        text(g,"ENDLESS ASCENDANCY",left+10,top+6,GOLD);
        int tabW=(panelW-20)/4;
        g.fill(left+8+page.ordinal()*(tabW+1),top+44,left+8+page.ordinal()*(tabW+1)+tabW,top+46,TEAL);
        var view=RpgNetwork.view();
        if(view==null){
            text(g,"Waiting for character data...",left+10,top+58,MUTED);
        }else switch(page){
            case CHARACTER -> character(g,view);
            case CLASSES -> classes(g,view);
            case SKILLS -> skills(g,view);
            case MASTERY -> mastery(g,view);
        }
        line(g,left+8,top+panelH-28,panelW-16);
        if(view!=null)clipped(g,view.characterClass().title()+"  |  Level "+compact(view.level())+"  |  Rank "+compact(view.rank()),left+10,top+panelH-19,panelW-88,MUTED);
        super.render(g,mouseX,mouseY,delta);
    }
    private void character(GuiGraphics g,RpgNetwork.Snapshot v){
        int x=left+10,y=top+52,w=panelW-20;
        text(g,"Level "+compact(v.level()),x,y,TEAL);
        String money="Essence "+compact(v.essence());
        text(g,money,x+w-font.width(money),y,GOLD);
        y+=13;
        text(g,"XP "+compact(v.xp())+" / "+compact(v.nextXp()),x,y,LIGHT);
        y+=11;
        g.fill(x,y,x+w,y+5,0xFF263547);
        int done=(int)(w*Math.clamp(v.xp()/(double)Math.max(1,v.nextXp()),0,1));
        g.fill(x,y,x+done,y+5,0xFF63C5AF);
        y+=9;
        text(g,"Mana "+v.mana()+"/100",x,y,LIGHT);
        String contract=(v.contractActive()?"Contract ":"Contract paused ")+v.contractKills()+"/"+v.contractTarget();
        clipped(g,contract,x+w/2,y,w/2,MUTED);
        y+=13;
        text(g,"Active character bonuses",x,y,GOLD);
        y+=12;
        int cellW=w/2, available=top+panelH-29-y;
        int row=Math.max(10,Math.min(15,available/5));
        var stats=Affixes.Stat.values();
        for(int i=0;i<stats.length;i++){
            int cx=x+(i/5)*cellW,cy=y+(i%5)*row;
            String value=String.format(Locale.ROOT,"%.1f%%",v.bonus(stats[i])*100);
            clipped(g,STAT_LABELS[i],cx,cy,cellW-font.width(value)-9,MUTED);
            text(g,value,cx+cellW-font.width(value)-5,cy,v.bonus(stats[i])>0?TEAL:LIGHT);
        }
    }
    private ItemStack icon(Classes.Archetype c){
        return switch(c){
            case VANGUARD -> new ItemStack(Items.IRON_SWORD);
            case WARDEN -> new ItemStack(Items.IRON_AXE);
            case RANGER -> new ItemStack(Items.BOW);
            case ARCANIST -> new ItemStack(EndlessAscendancy.FOCUS.get());
        };
    }
    private void classes(GuiGraphics g,RpgNetwork.Snapshot v){
        int lw=Math.min(120,(panelW-22)/2),x=left+lw+18,y=top+52,w=panelW-lw-26;
        var c=v.characterClass();
        g.renderItem(icon(c),x,y);
        clipped(g,c.title(),x+22,y+4,w-22,GOLD);y+=21;
        y=wrap(g,c.description(),x,y,w,LIGHT,3)+4;
        clipped(g,"Weapon: "+c.weapon().display(),x,y,w,TEAL);y+=13;
        text(g,"Fixed skills",x,y,GOLD);y+=12;
        for(var skill:c.skills()){clipped(g,"• "+skill.name(),x,y,w,LIGHT);y+=11;}
    }
    private void skills(GuiGraphics g,RpgNetwork.Snapshot v){
        int lw=Math.min(120,(panelW-22)/2),x=left+lw+18,y=top+52,w=panelW-lw-26;
        var skill=v.characterClass().skill(v.slot());
        clipped(g,skill.name()+"  [ "+ClientKeys.skillKey(v.slot())+" ]",x,y,w,GOLD);y+=13;
        y=wrap(g,skill.description(),x,y,w,LIGHT,2)+3;
        var p=skill.pattern();
        clipped(g,"Mana "+p.mana()+" | Base "+String.format(Locale.ROOT,"%.1fs",p.cooldown()/20.0),x,y,w,LIGHT);y+=12;
        clipped(g,"Weapon: "+skill.weapon().display(),x,y,w,v.weaponReady()?TEAL:0xFFF39B87);y+=12;
        text(g,v.weaponReady()?"Matching weapon equipped":"Matching weapon required",x,y,v.weaponReady()?TEAL:0xFFF39B87);y+=13;
        clipped(g,p.element().name()+" • "+p.form().name()+" • "+p.tempo().name(),x,y,w,MUTED);y+=12;
        clipped(g,"Rune: "+p.rune().name(),x,y,w,MUTED);y+=12;
        if(v.cooldown()>0&&y<top+panelH-30)text(g,"Recharging",x,y,0xFFF1CC83);
    }
    private int graphWidth(){return Math.max(110,(panelW-24)/2);}
    private int nodeWidth(){return Math.min(94,(graphWidth()-9)/2);}
    private int nodeX(int i){
        int x=left+8,w=graphWidth(),nw=nodeWidth();
        return i==1?x:i==2?x+w-nw:x+(w-nw)/2;
    }
    private int nodeY(int i){
        int row=Math.max(25,Math.min(45,(panelH-130)/2));
        int tier=i==0?0:i==3?2:1;
        return top+76+tier*row;
    }
    private int detailX(){return left+graphWidth()+18;}
    private int detailW(){return panelW-graphWidth()-26;}
    private void masteryWidgets(){
        int pw=(panelW-20)/4;
        for(Mastery.Path option:Mastery.Path.values()){
            addRenderableWidget(Button.builder(Component.literal(option.title),b->{
                path=option;selectedNode=option.nodes()[0];clearWidgets();init();
            }).bounds(left+8+option.ordinal()*(pw+1),top+50,pw,18).build());
        }
        Mastery.Node[] nodes=path.nodes();
        for(int i=0;i<nodes.length;i++){
            Mastery.Node node=nodes[i];
            String label=font.plainSubstrByWidth(node.title,nodeWidth()-6);
            addRenderableWidget(Button.builder(Component.literal(label),b->{
                selectedNode=node;refreshMasteryWidgets(RpgNetwork.view());
            }).bounds(nodeX(i),nodeY(i),nodeWidth(),18).build());
        }
        int dx=detailX(),dw=detailW();
        allocateButton=addRenderableWidget(Button.builder(Component.literal("Allocate +1"),b->request(RpgNetwork.ALLOCATE_MASTERY,selectedNode.ordinal()))
            .bounds(dx,top+panelH-67,dw,18).build());
        refundButton=addRenderableWidget(Button.builder(Component.literal("Refund all points"),b->request(RpgNetwork.REFUND_MASTERY,0))
            .bounds(dx,top+panelH-47,dw,18).build());
        refreshMasteryWidgets(RpgNetwork.view());
    }
    private void refreshMasteryWidgets(RpgNetwork.Snapshot v){
        previousMasteryView=v;
        if(allocateButton!=null)allocateButton.active=v!=null&&v.canAllocate(selectedNode);
        if(refundButton!=null)refundButton.active=v!=null&&Mastery.spent(v.masteryRanks())>0;
    }
    private void mastery(GuiGraphics g,RpgNetwork.Snapshot v){
        int nw=nodeWidth(),dx=detailX(),dy=top+76,dw=detailW();
        int rootCenter=nodeX(0)+nw/2,leftCenter=nodeX(1)+nw/2,rightCenter=nodeX(2)+nw/2;
        int rootBottom=nodeY(0)+18,branchTop=nodeY(1),splitY=(rootBottom+branchTop)/2;
        int branchBottom=nodeY(1)+18,capTop=nodeY(3),joinY=(branchBottom+capTop)/2;
        int link=0xFF42596C;
        g.fill(rootCenter,rootBottom,rootCenter+1,splitY+1,link);
        g.fill(leftCenter,splitY,rightCenter+1,splitY+1,link);
        g.fill(leftCenter,splitY,leftCenter+1,branchTop,link);
        g.fill(rightCenter,splitY,rightCenter+1,branchTop,link);
        g.fill(leftCenter,branchBottom,leftCenter+1,joinY+1,link);
        g.fill(rightCenter,branchBottom,rightCenter+1,joinY+1,link);
        g.fill(leftCenter,joinY,rightCenter+1,joinY+1,link);
        g.fill(rootCenter,joinY,rootCenter+1,capTop,link);
        int pw=(panelW-20)/4;
        g.fill(left+8+path.ordinal()*(pw+1),top+69,left+8+path.ordinal()*(pw+1)+pw,top+71,TEAL);
        var nodes=path.nodes();
        for(int i=0;i<nodes.length;i++){
            Mastery.Node node=nodes[i];int x=nodeX(i),y=nodeY(i);
            int rank=v.talentRank(node);
            if(node==selectedNode)g.fill(x-2,y-2,x+nw+2,y+20,TEAL);
            int color=rank>0?TEAL:Mastery.prior(v.masteryRanks(),node)>=node.requiredPrior?LIGHT:MUTED;
            String rankText=rank+"/"+node.maxRank;
            int tx=x+nw-font.width(rankText);
            text(g,rankText,tx,y+19,color);
        }
        g.fill(dx-5,dy-2,dx-4,top+panelH-30,0xFF344558);
        clipped(g,selectedNode.title,dx,dy,dw,GOLD);dy+=12;
        clipped(g,"Points: "+compact(v.masteryPoints())+"  |  Rank "+v.talentRank(selectedNode)+"/"+selectedNode.maxRank,dx,dy,dw,TEAL);dy+=13;
        dy=wrap(g,String.format(Locale.ROOT,"+%.1f%% %s per rank",selectedNode.perRank*100,selectedNode.stat.label),dx,dy,dw,LIGHT,2)+2;
        if(selectedNode.requiredPrior>0&&dy<top+panelH-77)
            wrap(g,"Requires "+selectedNode.requiredPrior+" earlier "+path.title+" ranks ("+Mastery.prior(v.masteryRanks(),selectedNode)+")",dx,dy,dw,MUTED,2);
        else if(!v.masteryEnabled()&&dy<top+panelH-77)clipped(g,"Mastery disabled by server",dx,dy,dw,0xFFF39B87);
    }
}

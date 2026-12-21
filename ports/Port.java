package ru.zlyka.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class Port {
  private static final Minecraft c = Minecraft.getInstance();
  private static final int PAPER=0xfff0f3ff, DIM=0xffaebad4, GLASS=0xdb111427;
  private static final Identifier LOGO=id("icon.png"), VEIL=id("veil.png"), HD=id("patterns4k.png"), SD=id("patterns.png");
  private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("zlvisuals",path); }
  private static final Path FILE=Path.of("config/zlvisuals/preview.properties");
  private static final Set<String> friends=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
  private static final String[] SOUNDS={"Нет","Кристалл","Стрела","Опыт","Колокол","Арфа","Крит","Свой WAV"};
  private static final String[] sections={"Оформление","Виджеты","Персонаж","Небо","Звуки","Руки"};
  private static final String[] names={
      "Тема","Масштаб","Текстуры","Переливание","Меню ZL",
      "Логотип и FPS","Координаты","Панель цели","Здоровье и еда","Прицел","Друзья в E",
      "Крылья F5","Размах","Скорость","Аура","Нимб",
      "Своя палитра","Красный","Зелёный","Синий","Яркость звёзд",
      "Попадание","Крит","Громкость","Импорт WAV",
      "По горизонтали","Высота","Дистанция","Размер"
  };
  private static final int[] starts={0,5,11,16,21,25,29};
  private static final int[] max={23,8,2,1,1,1,1,1,1,3,1,4,10,10,4,4,1,255,255,255,11,7,7,10,1,20,20,30,12};
  private static final int[] defaults={0,4,0,1,1,1,1,1,1,0,1,0,5,4,0,0,0,74,132,215,0,0,0,7,1,10,10,10,5};
  private static final int[] v=defaults.clone();
  private static final Properties props=new Properties();
  private static final int[] binds=new int[v.length], memory=defaults.clone();
  private static int tab;
  private static String notice="";
  private static long expires;
  static {
    if (Files.isRegularFile(FILE)) try(var r=Files.newBufferedReader(FILE)) {
      props.load(r);
      for(int i=0;i<v.length;i++){
        v[i]=Math.clamp(number("value."+i,v[i]),0,max[i]);
        binds[i]=number("key."+i,0);
      }
      tab=Math.clamp(number("tab",0),0,sections.length-1);
      for(String n:props.getProperty("friends","").split(","))if(n.matches("[a-zA-Z0-9_]{1,16}"))friends.add(n);
    } catch(Exception e){note("Ошибка чтения конфигурации");}
  }
  private static int number(String key,int fallback) {
    try{return Integer.parseInt(props.getProperty(key));}catch(NumberFormatException e){return fallback;}
  }
  private static void save() {
    try{
      Files.createDirectories(FILE.getParent());
      for(int i=0;i<v.length;i++){
        props.setProperty("value."+i,""+v[i]);props.setProperty("key."+i,""+binds[i]);
      }
      props.setProperty("tab",""+tab);
      props.setProperty("friends",String.join(",",friends));
      try(var w=Files.newBufferedWriter(FILE)){props.store(w,"ZL Visuals");}
    }catch(Exception e){note("Ошибка сохранения");}
  }
  static boolean hd(){return v[2]==2||v[2]==0&&c.getWindow().getWidth()>=2560;}
  private static int color(double offset){
    return Themes.paint(v[0],offset+(v[3]==1?System.nanoTime()%10000000000L/1e10:0),0xff8bd9ff);
  }
  static void rect(GuiGraphicsExtractor g,int x,int y,int w,int h,int col){if(w>0&&h>0)g.fill(x,y,x+w,y+h,col);}
  private static void text(GuiGraphicsExtractor g,String s,int x,int y,int size,int col){Face.print(g,s,x,y,size,true,col);}
  private static void logo(GuiGraphicsExtractor g,int x,int y,int d){g.blit(RenderPipelines.GUI_TEXTURED,LOGO,x,y,0f,0f,d,d,d,d);}
  private static void chip(GuiGraphicsExtractor g,int x,int y,int w,int h){Face.round(g,x,y,w,h,Math.min(6,h/3),GLASS);}
  static void note(String s){notice=s;expires=System.nanoTime()+2800000000L;}
  public static boolean key(int key,int action) {
    if(action!=InputConstants.PRESS||c.gui.screen()!=null||c.player==null)return false;
    if(key==InputConstants.KEY_RSHIFT){c.gui.setScreen(new Panel());return true;}
    for(int i=0;i<v.length;i++)if(key>0&&binds[i]==key){
      if(max[i]==1)v[i]^=1;else if(i==11||i==14||i==15||i==9){
        if(v[i]>0){memory[i]=v[i];v[i]=0;}else v[i]=Math.max(1,memory[i]);
      }else v[i]=(v[i]+1)%(max[i]+1);
      save();note(names[i]+"   "+value(i));return true;
    }
    return false;
  }
  private static String value(int i) {
    int a=v[i];
    return switch(i){
      case 0 -> a==6?"Лазурь":Themes.NAMES[a];
      case 1 -> (60+a*5)+" %";
      case 2 -> new String[]{"Авто","1K","4K"}[a];
      case 9 -> new String[]{"Обычный","Крест","Точка","Углы"}[a];
      case 11 -> new String[]{"Нет","Перья","Дракон","Мотылёк","Кристалл"}[a];
      case 14,15 -> new String[]{"Нет","Лотос","Схема","Руны","Луна"}[a];
      case 20 -> a==0?"Авто":(a-1)*10+" %";
      case 21,22 -> SOUNDS[a];
      case 24 -> a==0?"Удар":"Крит";
      case 25,26,27 -> String.format(Locale.ROOT,"%+.2f",(a-10)*.05);
      case 28 -> (50+a*10)+" %";
      default -> max[i]==1?(a==1?"Вкл":"Выкл"):""+a;
    };
  }
  static final class Panel extends Screen{
    int listen=-1;
    final long opened=System.nanoTime();
    Panel(){super(Component.literal("ZL Visuals"));}
    float zoom(){return Math.min(width/480f,height/330f)*(.60f+.05f*v[1]);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){save();super.onClose();}
    @Override public void onFilesDrop(List<Path> files){
      if(tab!=4||files.size()!=1)return;
      HitAudio.slot=v[24]==1;
      String result=HitAudio.install(files.get(0));
      if(result.startsWith("Загружен")){v[21+v[24]]=7;save();}
      note(result);
    }
    @Override public boolean keyPressed(KeyEvent e){
      if(listen!=-1){
        if(e.key()!=InputConstants.KEY_ESCAPE&&e.key()!=InputConstants.KEY_RSHIFT){
          int k=e.key()==InputConstants.KEY_BACKSPACE?0:e.key();
          for(int i=0;i<binds.length;i++)if(binds[i]==k)binds[i]=0;
          binds[listen]=k;save();
        }
        listen=-1;return true;
      }
      if(e.key()==InputConstants.KEY_RSHIFT){onClose();return true;}
      return super.keyPressed(e);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
      float z=zoom();double x=(e.x()-width/2f)/z+232,y=(e.y()-height/2f)/z+154;
      if(x<0||x>=464||y<0||y>=308)return false;
      listen=-1;
      if(x<125&&y>=59&&y<59+6*33){tab=(int)((y-59)/33);save();return true;}
      if(tab==0&&x>=144&&x<444&&y>=222&&y<264){
        int tile=(int)((x-144)/25)+12*(int)((y-222)/21);
        if(tile<Themes.NAMES.length)v[0]=tile;
      }else if(x>=144&&x<448&&y>=52&&y<52+(starts[tab+1]-starts[tab])*33){
        int i=starts[tab]+(int)((y-52)/33);
        if(x>=402){listen=i;return true;}
        if(e.button()==2)v[i]=defaults[i];
        else v[i]=Math.floorMod(v[i]+(e.button()==1?-1:1)*(max[i]==255?5:1),max[i]+1);
        if(i==21||i==22)sound(i==22);
      }else return false;
      save();return true;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
      float z=zoom();
      int x=(int)((mx-width/2f)/z+232), y=(int)((my-height/2f)/z+154);
      var m=g.pose();m.pushMatrix();m.translate(width/2f,height/2f);m.scale(z);
      m.translate(-232,-154+(float)(10*Math.exp(-(System.nanoTime()-opened)*1e-8)));
      Face.round(g,0,0,464,308,15,0xf20b0d1b);
      Face.round(g,7,7,118,294,12,0xff14182a);
      logo(g,15,16,31);text(g,"Visuals",51,22,17,PAPER);
      for(int i=0;i<sections.length;i++){
        int sy=59+i*33;
        if(tab==i||x<125&&y>=sy&&y<sy+31)Face.round(g,13,sy,106,29,8,tab==i?0xff303655:0xff22273c);
        text(g,sections[i],23,sy+7,13,tab==i?color(.08):PAPER);
      }
      text(g,"1.7.1    Preview",20,275,11,DIM);
      text(g,sections[tab],145,17,19,PAPER);
      text(g,"Бинд",408,25,11,DIM);
      for(int i=starts[tab];i<starts[tab+1];i++){
        int sy=52+(i-starts[tab])*33;
        boolean hot=x>=144&&x<448&&y>=sy&&y<sy+29;
        Face.round(g,143,sy,305,29,7,hot?0xff282e48:0xff191e31);
        text(g,names[i],151,sy+7,12,PAPER);
        text(g,value(i),293,sy+7,12,color(i*.04));
        Face.round(g,403,sy+3,41,23,5,0xff303754);
        String k=listen==i?"…":binds[i]==0?"+":InputConstants.getKey(new KeyEvent(binds[i],0,0)).getDisplayName().getString();
        text(g,Face.clip(k,32,11,true),409,sy+5,11,PAPER);
      }
      if(tab==0)for(int i=0;i<24;i++){
        int px=144+i%12*25,py=222+i/12*21;
        if(i==v[0]||x>=px&&x<px+23&&y>=py&&y<py+19)Face.round(g,px,py,23,19,4,PAPER);
        for(int n=0;n<6;n++)rect(g,px+2+3*n,py+3,3,13,Themes.paint(i,n/6.,0xff8bd9ff));
      }
      if(tab==3)Face.round(g,144,228,302,23,6,skyColor());
      String tip=listen!=-1?"Клавиша для бинда   •   Backspace — убрать":System.nanoTime()<expires?notice:
          tab==4?"Перетащите WAV до 3 с для импорта": "ЛКМ / ПКМ   изменить     •     СКМ   сбросить";
      if(tab==0&&listen<0&&x>=144&&x<444&&y>=222&&y<264){
        int hover=(x-144)/25+12*((y-222)/21);
        tip="Палитра   /   "+(hover==6?"Лазурь":Themes.NAMES[hover]);
      }
      text(g,Face.clip(tip,298,11,true),145,278,11,DIM);m.popMatrix();
    }
  }

  private static LivingEntity last;
  private static long visible;
  private static int attacked=-1;
  private static long attackTime;
  public static void attack(Entity target){
    if(target instanceof LivingEntity e){last=e;visible=System.nanoTime()+2700000000L;}
    attacked=target.getId();attackTime=System.nanoTime();
  }
  public static void crit(int target){
    if(target==attacked&&System.nanoTime()-attackTime<850000000L){sound(true);attacked=-1;}
  }
  private static void sound(boolean critical){
    int which=v[critical?22:21];float volume=v[23]*.1f;
    if(which==7){HitAudio.play(c,critical,volume);return;}
    if(which==0||volume==0)return;
    var event=switch(which){
      case 1 -> SoundEvents.AMETHYST_BLOCK_CHIME;
      case 2 -> SoundEvents.ARROW_HIT_PLAYER;
      case 3 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
      case 4 -> SoundEvents.BELL_BLOCK;
      case 5 -> SoundEvents.NOTE_BLOCK_HARP.value();
      default -> SoundEvents.PLAYER_ATTACK_CRIT;
    };
    c.getSoundManager().play(SimpleSoundInstance.forUI(event,1f,volume));
  }
  public static void hud(GuiGraphicsExtractor g){
    var p=c.player;
    if(p==null||c.gui.hud.isHidden())return;
    if(attacked!=-1&&System.nanoTime()-attackTime>145000000L){
      if(last!=null&&last.getId()==attacked&&last.hurtTime>0)sound(false);
      attacked=-1;
    }
    int y=6;
    if(v[5]==1){chip(g,6,y,115,19);logo(g,9,y+2,15);text(g,"Visuals",27,y+4,10,color(.01));text(g,c.getFps()+" FPS",68,y+5,9,PAPER);y+=22;}
    if(v[6]==1){
      String pos="XYZ   "+p.getBlockX()+"   "+p.getBlockY()+"   "+p.getBlockZ();
      chip(g,6,y,(int)Face.measure(pos,9,true)+15,17);text(g,pos,13,y+3,9,PAPER);y+=20;
    }
    if(v[8]==1){chip(g,6,y,114,17);text(g,"HP  "+(int)Math.ceil(p.getHealth())+"    Еда  "+p.getFoodData().getFoodLevel(),13,y+3,9,color(.19));}
    if(c.hitResult instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity e){last=e;visible=System.nanoTime()+1400000000L;}
    long left=visible-System.nanoTime();
    if(last!=null&&(left<0||last.level()!=p.level()||!last.isAlive()))last=null;
    if(v[7]==1&&last!=null){
      int x=g.guiWidth()/2-65,ty=g.guiHeight()-92+(int)(7*Math.max(0,1-left/210000000.));
      chip(g,x,ty,130,33);text(g,Face.clip(last.getName().getString(),85,10,true),x+6,ty+4,10,PAPER);
      text(g,(int)Math.ceil(last.getHealth())+" HP",x+94,ty+5,8,color(0));
      Face.round(g,x+6,ty+21,118,5,2,0xff282d46);
      int amount=Math.clamp(Math.round(last.getHealth()*118/last.getMaxHealth()),0,118);
      for(int i=0;i<amount;i+=3)rect(g,x+6+i,ty+21,Math.min(3,amount-i),5,color(i*.004));
    }
    if(System.nanoTime()<expires){chip(g,6,g.guiHeight()-33,168,18);text(g,Face.clip(notice,156,9,true),12,g.guiHeight()-29,9,PAPER);}
  }
  public static boolean cross(GuiGraphicsExtractor g){
    if(v[9]==0||c.player==null||c.player.isSpectator()||!c.options.getCameraType().isFirstPerson())return false;
    int x=g.guiWidth()/2,y=g.guiHeight()/2,col=color(0);
    if(v[9]==2)Face.round(g,x-1,y-1,3,3,1,col);
    else for(int i:new int[]{-1,1})for(int j:new int[]{-1,1}){
      int o=v[9]==3?j*4:0;
      rect(g,x+i*4-1,y+o,3,1,col);rect(g,x+o,y+i*4-1,1,3,col);
    }
    return true;
  }
  public static boolean command(String raw){
    String s=raw.trim();
    if(!s.matches("(?i)\\.friend(?:\\s.*)?"))return false;
    var m=java.util.regex.Pattern.compile("(?i)\\.friend\\s+(add|del)\\s+(\"?)([a-z0-9_]{1,16})\\2").matcher(s);
    String response=".friend add \"Alex\"   /   .friend del \"Alex\"   /   .friend list";
    if(s.equalsIgnoreCase(".friend list"))response=friends.isEmpty()?"Список пуст":String.join(", ",friends);
    else if(m.matches()){
      String n=m.group(3);
      if(m.group(1).equalsIgnoreCase("add"))response=friends.add(n)?"Добавлен "+n:"Уже в списке";
      else response=friends.remove(n)?"Удалён "+n:"Нет в списке";
      save();
    }
    c.gui.hud.getChat().addClientSystemMessage(Component.literal("ZL  •  "+response));
    return true;
  }
  public static void inventory(GuiGraphicsExtractor g){
    if(c.level==null||c.player==null||v[10]==0||friends.isEmpty())return;
    Player nearest=null;double best=256;
    for(var p:c.level.players()){
      double d=c.player.distanceToSqr(p);
      if(d<=best&&p!=c.player&&p.isAlive()&&!p.isSpectator()&&friends.contains(p.getGameProfile().name())&&!p.isInvisibleTo(c.player)&&c.player.hasLineOfSight(p)){
        nearest=p;best=d;
      }
    }
    if(nearest==null)return;
    int x=g.guiWidth()/2+94,y=g.guiHeight()/2-82;
    if(x+111>g.guiWidth()){x=g.guiWidth()-113;y=2;}
    chip(g,x,y,111,39);text(g,nearest.getGameProfile().name(),x+5,y+3,10,color(0));
    int n=0;
    for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND})
      g.item(nearest.getItemBySlot(slot),x+4+n++*17,y+18);
  }
  static int skyColor(){return 0xff000000|v[17]<<16|v[18]<<8|v[19];}
  public static void sky(SkyRenderState state){
    if(v[16]==1){
      state.skyColor=new org.joml.Vector3f(v[17]/255f,v[18]/255f,v[19]/255f); // MC263
      state.skyColor=skyColor(); // PRE263
    }
    if(v[20]>0)state.starBrightness=(v[20]-1)*.1f;
  }
  public static void hand(PoseStack pose,net.minecraft.world.InteractionHand hand){
    int sign=hand==net.minecraft.world.InteractionHand.MAIN_HAND?1:-1;
    if(c.player!=null&&c.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT)sign=-sign;
    pose.pushPose();pose.translate(sign*(v[25]-10)*.05f,(v[26]-10)*.05f,-(v[27]-10)*.05f);
    float size=.5f+v[28]*.1f;pose.scale(size,size,size);
  }
  public static void cosmetics(LivingEntityRenderState s,PoseStack pose,SubmitNodeCollector out){
    if(!(s instanceof AvatarRenderState a)||c.player==null||a.id!=c.player.getId()||!c.gameRenderer.mainCamera().isDetached()||
        c.gui.screen()!=null||a.isSpectator||a.isInvisible||c.player.isFallFlying()||c.player.isSwimming()||c.player.isSleeping())return;
    if(v[11]+v[14]+v[15]==0)return;
    var layer=RenderTypes.entityTranslucentEmissive(hd()?HD:SD);
    float time=a.ageInTicks;
    int base=color(.01),end=color(.32);
    if(v[11]>0){
      int tile=7+v[11];
      float flap=20+(float)Math.sin(time*v[13]*.046)*15;
      for(int sign:new int[]{-1,1}){
        pose.pushPose();pose.rotate(Axis.YP.rotationDegrees(-a.bodyRot));
        pose.translate(0,a.boundingBoxHeight*.71f,a.isCrouching?-.29f:-.2f);
        pose.rotate(Axis.YP.rotationDegrees(sign*flap));
        float scale=.5f+v[12]*.1f;
        pose.scale(scale*sign,scale,scale);
        out.submitCustomGeometry(pose,layer,(mat,buf)->quad(mat,buf,tile,false,base,end));
        pose.popPose();
      }
    }
    for(int i=14;i<16;i++)if(v[i]>0){
      int tile=v[i]-1;boolean halo=i==15;
      pose.pushPose();pose.translate(0,halo?a.boundingBoxHeight+.21f:.04f,0);
      pose.rotate(Axis.YP.rotationDegrees(time*(halo?-2:1.75f)));
      float radius=halo?.43f:1.08f;
      pose.scale(radius,1,radius);
      out.submitCustomGeometry(pose,layer,(mat,buf)->quad(mat,buf,tile,true,base,end));
      pose.popPose();
    }
  }
  private static void quad(PoseStack.Pose mat,VertexConsumer buf,int tile,boolean flat,int base,int end){
    // Quad axes in camera space. Mirroring a wing or switching F5 view can
    // reverse its winding. Keep the front lit without mirroring the pattern.
    var m=mat.pose();
    var uAxis=m.getColumn(0,new org.joml.Vector3f());
    var vAxis=m.getColumn(flat?2:1,new org.joml.Vector3f());
    if(!flat)vAxis.negate();
    boolean reverse=uAxis.cross(vAxis).dot(m.m30(),m.m31(),m.m32())>0;
    for(int step=0;step<4;step++){
      int n=reverse?(4-step)%4:step;
      int i=n==1||n==2?1:0,j=n/2;
      float u=(tile%4+.004f+i*.992f)/4, w=(tile/4+.004f+j*.992f)/4;
      buf.addVertex(mat,flat?i*2-1:i*1.48f,flat?0:.86f-j*1.72f+i*.08f,flat?j*2-1:0)
          .setColor(i==0?base:end).setUv(u,w).setOverlay(655360).setLight(15728880).setNormal(0,1,0);
    }
  }
  private static boolean list(Screen s){return s instanceof SelectWorldScreen||s instanceof JoinMultiplayerScreen;}
  public static boolean backdrop(Screen s,GuiGraphicsExtractor g){
    if(v[4]==0||!list(s)&&!(s instanceof TitleScreen))return false;
    g.fill(0,0,s.width,s.height,0xff0a0c1a);
    for(int i=0;i<3;i++){
      int y=(int)(s.height*(.09*i-.09+.04*Math.sin(i+System.nanoTime()*5e-10)));
      g.blit(RenderPipelines.GUI_TEXTURED,VEIL,0,y,0f,0f,s.width,s.height,s.width,s.height,color(.3*i));
    }
    if(list(s)){g.fill(0,0,s.width,s.height,0x99070917);logo(g,6,4,22);}
    return true;
  }
  private static int row(AbstractWidget w){
    if(!(w.getMessage().getContents() instanceof TranslatableContents t))return -1;
    return switch(t.getKey()){
      case "menu.singleplayer","menu.playdemo"->0;
      case "menu.multiplayer","menu.resetdemo"->1;
      case "menu.online"->2;
      case "menu.options"->3;
      case "menu.quit"->4;
      case "fml.menu.mods"->5;
      default->-1;
    };
  }
  private static int step(Screen s){return Math.clamp((s.height-36)/7,19,32);}
  public static void layout(TitleScreen s){
    if(v[4]==0)return;
    int small=0,r=step(s);
    for(var child:s.children())if(child instanceof AbstractWidget w){
      int i=row(w);
      if(i==5)w.setRectangle(76,20,s.width-136,7);
      else if(i>=0)w.setRectangle(Math.min(170,s.width/2),r-3,s.width/10,(s.height-7*r)/2+(i+2)*r);
      else if(w.getWidth()<=24)w.setRectangle(20,20,s.width-27-small++*24,7);
    }
  }
  public static boolean home(TitleScreen s,GuiGraphicsExtractor g,int mx,int my,float dt){
    if(v[4]==0)return false;
    backdrop(s,g);
    int r=step(s),x=s.width/10,y=(s.height-r*7)/2;
    logo(g,x,y,r*2-6);text(g,"Visuals",x+r*2,y+2,r,PAPER);
    text(g,"FABRIC    /    26.3",x+r*2,y+r+5,8,DIM);
    for(var child:s.children())if(child instanceof Renderable w)w.extractRenderState(g,mx,my,dt);
    return true;
  }
  public static boolean button(AbstractButton b,GuiGraphicsExtractor g){
    var s=c.gui.screen();
    if(v[4]==0||!list(s)&&!(s instanceof TitleScreen)||b.getWidth()<32)return false;
    int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();
    int size=Math.min(11,h-6);
    if(size<6)return false;
    boolean hot=b.active&&b.isHoveredOrFocused();
    Face.round(g,x,y,w,h,5,hot?0xff344061:0xff1a2037);
    if(hot||row(b)==0)Face.round(g,x+3,y+3,2,h-6,1,color(.1));
    String label=Face.clip(b.getMessage().getString(),w-10,size,true);
    text(g,label,x+(int)((w-Face.measure(label,size,true))*.5),y+(h-size)/2,size,b.active?PAPER:DIM);
    return true;
  }
}

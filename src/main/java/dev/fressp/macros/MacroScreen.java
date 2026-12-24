package dev.fressp.macros;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import static dev.fressp.macros.Model.*;

/** All controls are drawn and hit-tested here; no external GUI toolkit or vanilla widgets. */
public final class MacroScreen extends Screen {
    private static final int ACCENT=GlassTheme.HIGHLIGHT, TEXT=GlassTheme.TEXT, MUTED=GlassTheme.MUTED;
    private static final Style UI_FONT=Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("minecraft_macros","ui")));
    private static final String ATTRIBUTION="Powered by OneConfig - get OneConfig from the original creators at https://polyfrost.org/oneconfig";
    private record Hit(int x,int y,int w,int h,Runnable run,String tip) {
        boolean contains(double mx,double my) { return mx>=x && my>=y && mx<x+w && my<y+h; }
    }
    private final MacrosClient app;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String,Float> hover = new HashMap<>();
    private final Deque<String> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private Macro macro;
    private int tab, selected=-1, scroll, drag=-1, drop=-1, pickerScroll, recordMode;
    private boolean picker, menu, sortReverse, dirty;
    private String search="", status="", promptTitle, input="", captureTitle;
    private Consumer<String> submit;
    private BiConsumer<Boolean,Integer> capture;
    private boolean captureMouse;
    private boolean captureAny;
    private List<String> choices;
    private String choiceTitle;
    private IntConsumer choose;
    private int choiceScroll;
    private int mouseX,mouseY,left,timelineTop=110,rowHeight=25;
    private long lastFrame=System.nanoTime();
    private float elapsed;
    private float uiScale=1f;
    private int bodyBottom, footerHeight;
    private long pressedUntil;
    private double pressedX=-1,pressedY=-1;

    public MacroScreen(MacrosClient app) {
        super(Component.literal("Macros for Minecraft")); this.app=app;
        macro=app.store.macro(app.store.config.selectedMacro);
        if(macro==null)macro=app.store.config.macros.getFirst();
        status=app.store.error.isEmpty()?app.notice:app.store.error;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float dt) { }
    private Component styled(String text) {return Component.literal(text).withStyle(UI_FONT);}
    private int textWidth(String text) {return font.width(styled(text));}
    private String fit(String text,int width) {
        int lo=0,hi=text.length();
        while(lo<hi){int mid=(lo+hi+1)/2;if(textWidth(text.substring(0,mid))<=Math.max(0,width))lo=mid;else hi=mid-1;}
        if(lo>0 && Character.isHighSurrogate(text.charAt(lo-1)))lo--;
        return text.substring(0,lo);
    }
    private void text(GuiGraphics g,String t,int x,int y,int color) { g.drawString(font,styled(t),x,y,color,false); }
    private void button(GuiGraphics g,String id,String label,int x,int y,int w,int h,boolean accent,Runnable run,String tip) {
        Hit hit=new Hit(x,y,w,h,run,tip); hits.add(hit);
        float target=hit.contains(mouseX,mouseY)?1:0;
        float a=hover.getOrDefault(id,0f); a += (target-a)*Math.min(1,elapsed/0.10f); hover.put(id,a);
        boolean pressed=System.nanoTime()<pressedUntil && hit.contains(pressedX,pressedY);
        GlassTheme.button(g,x,y,w,h,accent,a,pressed);
        text(g,fit(label,w-12),x+6,y+(h-10)/2,TEXT);
    }
    private void button(GuiGraphics g,String label,int x,int y,int w,Runnable run) { button(g,label+":"+x+":"+y,label,x,y,w,20,false,run,""); }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        int screenWidth=width,screenHeight=height;
        uiScale=Math.min(1f,Math.min(width/640f,height/360f));
        width=Math.round(width/uiScale);height=Math.round(height/uiScale);
        g.pose().pushMatrix();g.pose().scale(uiScale,uiScale);
        try {renderCanvas(g,(int)(mx/uiScale),(int)(my/uiScale),dt);}
        finally {g.pose().popMatrix();width=screenWidth;height=screenHeight;}
    }
    private void renderCanvas(GuiGraphics g,int mx,int my,float dt) {
        long now=System.nanoTime(); elapsed=Math.min(.1f,(now-lastFrame)/1_000_000_000f); lastFrame=now;
        mouseX=mx; mouseY=my; hits.clear(); left=width>=560?156:Math.max(87,width/4);
        var creditLines=font.split(styled(ATTRIBUTION),width-20);
        footerHeight=23+creditLines.size()*11;bodyBottom=height-footerHeight-6;
        renderBlurredBackground(g);
        g.fillGradient(0,0,width,height,0xd0101827,0xe0080f1b);
        g.fillGradient(0,0,width,height,0x202b4bff,0x001b314b);
        GlassTheme.rounded(g,8,4,18,19,5,0xff5276ff,0xff293ece);
        text(g,"M",13,8,TEXT); text(g,"MACROS FOR MINECRAFT",34,9,TEXT);
        button(g,"Close",width-56,4,48,this::onClose);
        button(g,"tab0","MY MACROS",10,32,102,22,tab==0,()->{tab=0;scroll=0;},"Timeline editor");
        button(g,"tab1","KEY BINDS",118,32,94,22,tab==1,()->{tab=1;scroll=0;},"Bindings and profiles");
        text(g,fit(app.store.active().name,width-235),222,39,MUTED);
        if(tab==0) renderEditor(g); else renderBinds(g);
        if(picker) {g.nextStratum();renderPicker(g);}
        if(menu) {g.nextStratum();renderMenu(g);}
        if(promptTitle!=null || capture!=null || choices!=null) {g.nextStratum();renderModal(g);}
        else for(Hit h:hits) if(!h.tip.isEmpty() && h.contains(mx,my)) {
            int tw=Math.min(width-16,textWidth(h.tip)+16), tx=Math.min(mx+8,width-tw-4),ty=Math.min(my+18,bodyBottom-22);
            g.nextStratum();
            GlassTheme.panel(g,tx,ty,tw,21); text(g,fit(h.tip,tw-12),tx+6,ty+5,TEXT); break;
        }
        g.nextStratum();g.fill(0,height-footerHeight,width,height,0xd0101826);
        g.fill(10,height-footerHeight,width-10,height-footerHeight+1,0x305a7fae);
        String footer=status.isEmpty()?keyName(false,app.store.config.editorKey)+" editor  /  "+keyName(false,app.store.config.stopRecordKey)+" stop recording  /  "+keyName(false,app.store.config.panicKey)+" panic":status;
        text(g,fit(footer,width-20),10,height-footerHeight+5,app.store.error.isEmpty()?MUTED:0xffffa28c);
        int creditY=height-footerHeight+19;
        for(var line:creditLines){g.drawString(font,line,10,creditY,0xffa9b9d8,false);creditY+=11;}
    }
    private void renderEditor(GuiGraphics g) {
        int pickerWidth=Math.min(210,width-141);
        button(g,"picker",macro.name+(dirty?" *":"")+"  v",10,61,pickerWidth,22,false,()->{picker=!picker;menu=false;},"Select, search and sort macros");
        button(g,"...",pickerWidth+16,62,25,()->{menu=!menu;picker=false;});
        button(g,"New Macro",pickerWidth+47,62,83,this::newMacro);
        GlassTheme.panel(g,10,91,left-10,bodyBottom-91);
        text(g,"ADD",20,103,MUTED);
        button(g,"Delay",17,116,left-24,()->{checkpoint();macro.steps.add(insertion(),new Step(Type.DELAY,0,false,macro.defaultDelay));});
        button(g,width>=560?"Keyboard Function":"Keyboard",17,140,left-24,()->captureInput("Press a keyboard key",false,(mouse,code)->addPair(false,code)));
        button(g,width>=560?"Mouse Function":"Mouse",17,164,left-24,()->captureInput("Click a mouse button (1-8)",true,(mouse,code)->addPair(true,code)));
        button(g,"Loop",17,188,left-24,()->{checkpoint();int pos=insertion();macro.steps.add(pos,new Step(Type.LOOP_START,0,false,0));macro.steps.add(new Step(Type.LOOP_END,0,false,0));});
        if(height>325) {
            text(g,"ROW TOOLS",20,241,MUTED);
            text(g,"Drag to reorder",20,257,MUTED);
            text(g,"Double-click edit",20,271,MUTED);
            text(g,"Right-click edge",20,285,MUTED);
            text(g,"Delete removes",20,299,MUTED);
        }
        int x=left+8,w=width-x-10;
        GlassTheme.panel(g,x,91,width-x-10,bodyBottom-91);
        // Toolbar wraps on narrow GUI scales.
        button(g,"delay","Delay "+macro.defaultDelay+" ms",x+5,95,Math.min(113,w/2-7),20,false,
            ()->ask("Default delay (milliseconds)",""+macro.defaultDelay,v->{long n=number(v,0,86400000);checkpoint();macro.defaultDelay=n;}),"Default delay for newly added inputs");
        button(g,"record","Record",x+Math.min(120,w/2),95,Math.max(45,Math.min(66,w/2-5)),20,true,
            ()->{checkpoint();app.startRecording(macro,recordMode);},"Record gameplay; F8 stops and returns here");
        timelineTop=143;
        button(g,"delaymode","Timing: "+new String[]{"Recorded","Fixed","None"}[recordMode],x+5,119,Math.min(113,w/2-7),20,false,
            ()->recordMode=(recordMode+1)%3,"Cycle recording delay options");
        button(g,"Undo",x+Math.min(120,w/2),119,42,this::undo);
        if(w>=245) {
            button(g,"Redo",x+166,119,42,this::redo);
            button(g,"Save",width-65,95,49,this::save);
        } else {
            timelineTop=167; button(g,"Redo",x+5,143,42,this::redo); button(g,"Save",x+52,143,48,this::save);
        }
        int visible=Math.max(1,(bodyBottom-1-timelineTop)/rowHeight);
        scroll=Math.max(0,Math.min(scroll,Math.max(0,macro.steps.size()-visible)));
        g.enableScissor(x,timelineTop,width-10,bodyBottom);
        for(int i=scroll;i<Math.min(macro.steps.size(),scroll+visible+1);i++) {
            Step s=macro.steps.get(i); int y=timelineTop+(i-scroll)*rowHeight;
            boolean over=myOver(x,y,w,rowHeight);
            GlassTheme.rounded(g,x+4,y+1,w-9,rowHeight-3,4,i==selected?0xb02b4b97:over?0x8041597a:0x182f4362,i==selected?0xa0213870:over?0x60324766:0x10304058);
            int color=s.type==Type.KEY?ACCENT:s.type==Type.MOUSE?0xffffc178:s.type==Type.DELAY?0xff9db0c9:0xffc0a1ff;
            GlassTheme.icon(g,s.type,x+10,y+7,color);
            String label=switch(s.type) {
                case DELAY -> s.ms+" ms";
                case KEY,MOUSE -> (s.down?"\u2193  ":"\u2191  ")+keyName(s.type==Type.MOUSE,s.code);
                case LOOP_START -> "Loop x"+s.count;
                case LOOP_END -> "End loop";
            };
            text(g,fit(label,w-75),x+29,y+9,TEXT);
            int index=i;
            button(g,"edit"+i,"...",width-56,y+3,18,18,false,()->edit(index),"Edit row");
            button(g,"del"+i,"x",width-35,y+3,18,18,false,()->remove(index),"Delete row");
        }
        if(macro.steps.isEmpty()) text(g,fit("Add an input or click Record",w-24),x+12,timelineTop+18,MUTED);
        if(drop>=0 && drag>=0) g.fill(x,timelineTop+(drop-scroll)*rowHeight,width-12,timelineTop+(drop-scroll)*rowHeight+2,ACCENT);
        g.disableScissor();
        hits.removeIf(h->h.y>=timelineTop && h.y+h.h>bodyBottom);
        if(macro.steps.size()>visible) {
            int track=bodyBottom-1-timelineTop, thumb=Math.max(10,track*visible/macro.steps.size());
            int sy=timelineTop+(track-thumb)*scroll/Math.max(1,macro.steps.size()-visible);
            GlassTheme.rounded(g,width-15,sy,3,thumb,1,0xff809dca,0xff456aa4);
        }
    }
    private boolean myOver(int x,int y,int w,int h) {return mouseX>=x && mouseX<x+w && mouseY>=y && mouseY<y+h;}
    private void renderPicker(GuiGraphics g) {
        hits.clear(); int w=Math.min(310,width-20), bottom=Math.min(bodyBottom,340);
        GlassTheme.panel(g,10,84,w,bottom-84);
        button(g,"Search: "+search,18,92,w-16,()->ask("Search macros",search,v->{search=v;pickerScroll=0;picker=true;}));
        button(g,"sort",sortReverse?"Sort: Z to A":"Sort: A to Z",18,118,w-16,20,false,()->sortReverse=!sortReverse,"Grouped by folder, then name");
        List<Macro> list=app.store.config.macros.stream().filter(m->(m.folder+"/"+m.name).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
            .sorted(Comparator.comparing((Macro m)->m.folder.toLowerCase(Locale.ROOT)).thenComparing(m->m.name.toLowerCase(Locale.ROOT))).toList();
        if(sortReverse) {list=new ArrayList<>(list);Collections.reverse(list);}
        int count=Math.max(1,(bottom-148)/24); pickerScroll=Math.max(0,Math.min(pickerScroll,Math.max(0,list.size()-count)));
        for(int i=pickerScroll;i<Math.min(list.size(),pickerScroll+count);i++) {
            Macro m=list.get(i);String name=(m.folder.isBlank()?"":m.folder+" / ")+m.name;
            button(g,"pick"+m.id,name,18,145+(i-pickerScroll)*24,w-16,22,m==macro,()->select(m),"");
        }
    }
    private void renderMenu(GuiGraphics g) {
        hits.clear(); int x=Math.min(width-160,Math.min(210,width-141)+16),y=85;
        GlassTheme.panel(g,x-2,y-2,154,174);
        String[] names={"Add","Import","Rename","Duplicate","Export","Delete","Folder"};
        Runnable[] actions={this::newMacro,this::importMacro,()->ask("Rename macro",macro.name,v->{if(v.isBlank())throw new IllegalArgumentException("Name required");checkpoint();macro.name=v;}),this::duplicate,this::exportMacro,this::deleteMacro,
            ()->ask("Folder (blank = root)",macro.folder,v->{checkpoint();macro.folder=v;})};
        for(int i=0;i<names.length;i++) {Runnable action=actions[i];button(g,names[i],x+3,y+3+i*23,144,()->{menu=false;action.run();});}
    }
    private void renderModal(GuiGraphics g) {
        hits.clear();g.fill(0,0,width,height,0xb0060d1b);
        if(choices!=null) {
            int w=Math.min(380,width-24),x=(width-w)/2,y=24,bottom=bodyBottom;
            GlassTheme.panel(g,x,y,w,bottom-y);
            text(g,fit(choiceTitle,w-75),x+10,y+12,TEXT);
            button(g,"Cancel",x+w-63,y+5,55,()->choices=null);
            int count=Math.max(1,(bottom-y-38)/24);choiceScroll=Math.max(0,Math.min(choiceScroll,Math.max(0,choices.size()-count)));
            for(int i=choiceScroll;i<Math.min(choices.size(),choiceScroll+count);i++) {
                int index=i;button(g,choices.get(i),x+8,y+33+(i-choiceScroll)*24,w-16,()->{choices=null;choose.accept(index);});
            }
            return;
        }
        int w=Math.min(400,width-24),x=(width-w)/2,y=Math.max(15,(height-126)/2);
        GlassTheme.panel(g,x,y,w,126);
        text(g,fit(capture!=null?captureTitle:promptTitle,w-20),x+10,y+14,TEXT);
        if(capture==null) {
            GlassTheme.rounded(g,x+10,y+35,w-20,26,5,0xff0c1423,0xff111e30);
            // Show the end of long paths while editing.
            String tail=input;while(textWidth(tail)>w-30 && !tail.isEmpty())tail=tail.substring(1);
            text(g,tail+((System.currentTimeMillis()/500)%2==0?"_":""),x+15,y+44,ACCENT);
            button(g,"OK",x+w-118,y+82,48,this::submitPrompt);
        } else text(g,"Escape cancels",x+10,y+44,MUTED);
        button(g,"Cancel",x+w-64,y+82,54,()->{promptTitle=null;capture=null;});
        text(g,fit(status,w-20),x+10,y+110,MUTED);
    }
    private void renderBinds(GuiGraphics g) {
        Profile profile=app.store.active();
        int pw=Math.max(100,width-202);
        button(g,"profile",profile.name+"  v",10,62,pw,22,true,
            ()->choose("Select profile",app.store.config.profiles.stream().map(p->p.name).toList(),i->{app.switchProfile(app.store.config.profiles.get(i).id);scroll=0;}),"Select active macro profile");
        button(g,"+",width-186,63,24,()->ask("New profile name","New Profile",v->{if(v.isBlank())throw new IllegalArgumentException("Name required");Profile p=new Profile();p.name=v;app.store.config.profiles.add(p);app.switchProfile(p.id);}));
        button(g,"Rename",width-157,63,57,()->ask("Rename profile",profile.name,v->{if(v.isBlank())throw new IllegalArgumentException("Name required");profile.name=v;save();}));
        button(g,"Copy",width-96,63,42,()->{
            Profile p=Store.JSON.fromJson(Store.JSON.toJson(profile),Profile.class);p.id=UUID.randomUUID().toString();p.name+=" Copy";for(Bind b:p.binds)b.id=UUID.randomUUID().toString();
            app.store.config.profiles.add(p);app.switchProfile(p.id);
        });
        button(g,"Del",width-50,63,40,()->deleteProfile(profile));
        button(g,"+ Macro bind",10,90,102,()->{Bind b=new Bind();b.macroId=macro.id;profile.binds.add(b);save();});
        button(g,"+ Profile key",118,90,108,()->{Switch s=new Switch();s.first=profile.id;app.store.config.switches.add(s);save();});
        button(g,"Keys",232,90,49,this::settingsKeys);
        int top=118,bottom=bodyBottom,total=profile.binds.size()+app.store.config.switches.size();
        int row=68,visible=Math.max(1,(bottom-top)/row);scroll=Math.max(0,Math.min(scroll,Math.max(0,total-visible)));
        g.enableScissor(10,top,width-10,bottom);
        for(int index=scroll;index<Math.min(total,scroll+visible+1);index++) {
            int y=top+(index-scroll)*row;GlassTheme.panel(g,10,y,width-20,row-7);
            if(index<profile.binds.size()) {
                Bind b=profile.binds.get(index);Macro m=app.store.macro(b.macroId);
                button(g,"trigger"+index,keyName(b.mouse,b.code),16,y+5,91,20,false,
                    ()->captureAny("Press any key or mouse button",(mouse,code)->{b.mouse=mouse;b.code=code;save();}),"Keyboard or mouse, including Mouse 4 and 5");
                button(g,"macro"+index,m==null?"Choose macro":m.name,113,y+5,Math.max(70,width-159),20,false,
                    ()->choose("Macro for this bind",app.store.config.macros.stream().map(a->a.folder.isEmpty()?a.name:a.folder+" / "+a.name).toList(),i->{b.macroId=app.store.config.macros.get(i).id;save();}),"Choose macro");
                button(g,"x",width-39,y+5,22,()->{app.playback.stop(b.id);profile.binds.remove(b);save();});
                button(g,"mode"+index,modeName(b.mode)+"  v",16,y+30,156,20,true,
                    ()->choose("Playback behavior",List.of("Play Once","Repeat while held","Toggle until pressed again"),i->{b.mode=Mode.values()[i];save();}),"Playback is stopped by screens, focus loss and panic");
                String conflict=conflict(b.mouse,b.code,b,null);
                if(conflict.isEmpty()) text(g,"Ready",180,y+36,MUTED);
                else button(g,"conflict"+index,"! "+conflict,180,y+30,Math.max(20,width-196),20,false,()->status=conflict,conflict);
            } else {
                Switch s=app.store.config.switches.get(index-profile.binds.size());
                button(g,"switchkey"+index,keyName(s.mouse,s.code),16,y+5,91,20,false,
                    ()->captureAny("Profile switch: press a key or mouse button",(mouse,code)->{s.mouse=mouse;s.code=code;save();}),"Global profile switch key");
                button(g,"target"+index,"To: "+profileName(s.first),113,y+5,Math.max(70,width-159),20,false,
                    ()->choose("Switch to profile",app.store.config.profiles.stream().map(p->p.name).toList(),i->{s.first=app.store.config.profiles.get(i).id;save();}),"First target profile");
                button(g,"x",width-39,y+5,22,()->{app.store.config.switches.remove(s);save();});
                button(g,"second"+index,s.second.isBlank()?"One-way switch":"Alternate: "+profileName(s.second),16,y+30,156,20,true,
                    ()->{List<String> names=new ArrayList<>();names.add("One-way (no alternate)");names.addAll(app.store.config.profiles.stream().map(p->p.name).toList());
                        choose("Optional second profile on the same key",names,i->{s.second=i==0?"":app.store.config.profiles.get(i-1).id;save();});},"Set two targets to alternate profiles with this key");
                String conflict=conflict(s.mouse,s.code,null,s);
                if(conflict.isEmpty())text(g,fit("Profile switch",width-193),180,y+36,MUTED);
                else button(g,"conflict"+index,"! "+conflict,180,y+30,Math.max(20,width-196),20,false,()->status=conflict,conflict);
            }
        }
        if(total==0)text(g,"Add a macro bind or a profile switch key.",18,top+14,MUTED);
        g.disableScissor();
        // Remove hit targets outside the clipped list viewport.
        hits.removeIf(h->h.y>=top && h.y+h.h>bottom);
    }
    private String profileName(String id) {return app.store.config.profiles.stream().filter(p->p.id.equals(id)).map(p->p.name).findFirst().orElse("Missing profile");}
    private static String modeName(Mode m){return switch(m){case ONCE->"Play Once";case HELD->"Repeat while held";case TOGGLE->"Toggle";};}
    private String conflict(boolean mouse,int code,Bind self,Switch switchSelf) {
        if(code<0)return "Choose a trigger";
        if(!mouse && (code==app.store.config.editorKey||code==app.store.config.panicKey||code==app.store.config.stopRecordKey))return "Reserved mod key";
        for(Bind b:app.store.active().binds)if(b!=self&&b.mouse==mouse&&b.code==code)return "Conflicts with macro bind";
        for(Switch s:app.store.config.switches)if(s!=switchSelf&&s.mouse==mouse&&s.code==code)return "Conflicts with profile key";
        for(net.minecraft.client.KeyMapping key:minecraft.options.keyMappings) {
            boolean match=mouse?key.matchesMouse(new MouseButtonEvent(0,0,new MouseButtonInfo(code,0))):key.matches(new KeyEvent(code,0,0));
            if(match)return "Minecraft: "+Component.translatable(key.getName()).getString();
        }
        return "";
    }
    private void deleteProfile(Profile profile) {
        if(app.store.config.profiles.size()==1){status="Keep at least one profile";return;}
        ask("Type DELETE to remove "+profile.name,"",v->{if(!v.equals("DELETE"))throw new IllegalArgumentException("Type DELETE exactly");
            app.playback.stopAll();app.store.config.profiles.remove(profile);app.store.config.switches.removeIf(s->s.first.equals(profile.id));
            for(Switch s:app.store.config.switches)if(s.second.equals(profile.id))s.second="";
            app.switchProfile(app.store.config.profiles.getFirst().id);
        });
    }
    private void settingsKeys() {
        choose("Mod control keys",List.of("Editor: "+keyName(false,app.store.config.editorKey),"Stop recording: "+keyName(false,app.store.config.stopRecordKey),"Panic: "+keyName(false,app.store.config.panicKey)),i->
            captureInput("Choose keyboard key (Escape cancels)",false,(mouse,code)->{
                int[] keys={app.store.config.editorKey,app.store.config.stopRecordKey,app.store.config.panicKey};
                for(int k=0;k<keys.length;k++)if(k!=i&&keys[k]==code){status="Mod control keys must differ";return;}
                if(i==0)app.store.config.editorKey=code;else if(i==1)app.store.config.stopRecordKey=code;else app.store.config.panicKey=code;save();
            }));
    }
    private void choose(String title,List<String> items,IntConsumer action) {choices=items;choiceTitle=title;choose=action;choiceScroll=0;}
    private int insertion() { return selected>=0?Math.min(selected+1,macro.steps.size()):macro.steps.size(); }
    private void checkpoint() { undo.push(Store.JSON.toJson(macro));if(undo.size()>100)undo.removeLast();redo.clear();dirty=true;status="Unsaved changes"; }
    private void restore(String json) {
        Macro restored=Store.JSON.fromJson(json,Macro.class);int at=app.store.config.macros.indexOf(macro);app.store.config.macros.set(at,restored);macro=restored;selected=-1;dirty=true;
    }
    private void undo() {if(!undo.isEmpty()){redo.push(Store.JSON.toJson(macro));restore(undo.pop());status="Undone";}}
    private void redo() {if(!redo.isEmpty()){undo.push(Store.JSON.toJson(macro));restore(redo.pop());status="Redone";}}
    private void save() {app.store.save();status=app.store.error.isEmpty()?"Saved":app.store.error;if(app.store.error.isEmpty())dirty=false;}
    private void select(Macro m) {macro=m;app.store.config.selectedMacro=m.id;picker=false;selected=-1;scroll=0;undo.clear();redo.clear();dirty=false;}
    private void newMacro() {Macro m=new Macro();m.name="Macro "+(app.store.config.macros.size()+1);app.store.config.macros.add(m);select(m);save();}
    private void duplicate() {Macro m=Store.copy(macro);m.id=UUID.randomUUID().toString();m.name+=" Copy";app.store.config.macros.add(m);select(m);save();}
    private void deleteMacro() {
        ask("Type DELETE to delete "+macro.name,"",v->{if(!v.equals("DELETE"))throw new IllegalArgumentException("Type DELETE exactly");
            String id=macro.id;app.store.config.macros.remove(macro);for(Profile p:app.store.config.profiles)p.binds.removeIf(b->b.macroId.equals(id));
            if(app.store.config.macros.isEmpty())app.store.config.macros.add(new Macro());select(app.store.config.macros.getFirst());save();});
    }
    private void importMacro() { ask("Import JSON: full file path","",v->{
        Path path=Path.of(v);if(Files.size(path)>8_000_000)throw new IllegalArgumentException("File exceeds 8 MB");
        Macro m=Store.JSON.fromJson(Files.readString(path),Macro.class);Store.validateMacro(m);m.id=UUID.randomUUID().toString();app.store.config.macros.add(m);select(m);save();
    }); }
    private void exportMacro() {ask("Export filename (in config/minecraft-macros/exports)",macro.name.replaceAll("[^a-zA-Z0-9_-]","_")+".json",v->{
        Store.validateMacro(macro);if(!v.matches("[a-zA-Z0-9_.-]+\\.json") || v.contains(".."))throw new IllegalArgumentException("Use a plain .json filename");
        Path folder=app.store.dir.resolve("exports");Files.createDirectories(folder);Files.writeString(folder.resolve(v),Store.JSON.toJson(macro));status="Exported: "+folder.resolve(v);
    });}
    private void addPair(boolean mouse,int code) {
        checkpoint();int at=insertion();Type type=mouse?Type.MOUSE:Type.KEY;
        macro.steps.add(at++,new Step(type,code,true,0));
        if(macro.defaultDelay>0)macro.steps.add(at++,new Step(Type.DELAY,0,false,macro.defaultDelay));
        macro.steps.add(at,new Step(type,code,false,0));
    }
    private void remove(int index) {
        checkpoint();Step step=macro.steps.get(index);
        if(step.type==Type.LOOP_START || step.type==Type.LOOP_END) {
            int direction=step.type==Type.LOOP_START?1:-1,depth=0,other=-1;
            for(int i=index;i>=0&&i<macro.steps.size();i+=direction) {
                Type t=macro.steps.get(i).type;
                if(t==step.type)depth++;else if(t==(direction==1?Type.LOOP_END:Type.LOOP_START))depth--;
                if(depth==0){other=i;break;}
            }
            if(other>=0){macro.steps.remove(Math.max(index,other));macro.steps.remove(Math.min(index,other));}else macro.steps.remove(index);
        } else macro.steps.remove(index);
        selected=Math.min(index,macro.steps.size()-1);
    }
    private void edit(int index) {
        if(index<0||index>=macro.steps.size())return;Step s=macro.steps.get(index);
        switch(s.type) {
            case DELAY -> ask("Delay (milliseconds)",""+s.ms,v->{long n=number(v,0,86400000);checkpoint();s.ms=n;});
            case LOOP_START -> ask("Loop repetitions (1-10000)",""+s.count,v->{int n=(int)number(v,1,10000);checkpoint();s.count=n;});
            case LOOP_END -> status="Loop end; edit its matching start to change count";
            case KEY,MOUSE -> captureInput("Choose new input; right-click row toggles down/up",s.type==Type.MOUSE,(mouse,code)->{checkpoint();s.code=code;});
        }
    }
    private interface Submission {void accept(String s) throws Exception;}
    private void ask(String title,String initial,Submission action) {
        promptTitle=title;input=initial;picker=false;menu=false;status="";
        submit=v->{try{action.accept(v);promptTitle=null;}catch(Exception e){status=e.getMessage()==null?"Invalid value":e.getMessage();}};
    }
    private void submitPrompt(){if(submit!=null)submit.accept(input.trim());}
    private static long number(String value,long min,long max) {long n=Long.parseLong(value);if(n<min||n>max)throw new IllegalArgumentException("Enter "+min+" to "+max);return n;}
    private void captureInput(String title,boolean mouse,BiConsumer<Boolean,Integer> action) {captureTitle=title;capture=action;captureMouse=mouse;captureAny=false;picker=false;menu=false;}
    private void captureAny(String title,BiConsumer<Boolean,Integer> action) {captureInput(title,false,action);captureAny=true;}
    public static String keyName(boolean mouse,int code) {
        if(code<0)return "Unbound";
        if(mouse)return switch(code){case 0->"Left Click";case 1->"Right Click";case 2->"Middle Click";default->"Mouse "+(code+1);};
        return InputConstants.Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice) {
        event=scaled(event);
        pressedX=event.x();pressedY=event.y();pressedUntil=System.nanoTime()+120_000_000L;
        if(capture!=null && (captureMouse||captureAny)) {BiConsumer<Boolean,Integer> action=capture;capture=null;action.accept(true,event.button());UiSounds.tick();return true;}
        if(capture!=null)return true;
        if(promptTitle!=null||choices!=null) {clickHit(event);return true;}
        if(picker||menu) {if(!clickHit(event)){picker=false;menu=false;}return true;}
        if(clickHit(event))return true;
        if(tab==0 && event.x()>=left+8 && event.y()>=timelineTop && event.y()<bodyBottom) {
            int i=scroll+((int)event.y()-timelineTop)/rowHeight;
            if(i<macro.steps.size()) {
                selected=i;
                if(event.button()==1) {Step s=macro.steps.get(i);if(s.type==Type.KEY||s.type==Type.MOUSE){checkpoint();s.down=!s.down;}}
                else if(twice)edit(i);else {drag=i;drop=i;}
            } return true;
        }
        return true;
    }
    private boolean clickHit(MouseButtonEvent e) {
        for(int i=hits.size()-1;i>=0;i--) {Hit h=hits.get(i);if(h.contains(e.x(),e.y())) {app.sound(1f);h.run.run();return true;}}return false;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        e=scaled(e);
        if(drag>=0) {
            if(e.y()<timelineTop+10)scroll=Math.max(0,scroll-1);
            if(e.y()>bodyBottom-12)scroll=Math.min(Math.max(0,macro.steps.size()-1),scroll+1);
            drop=Math.max(0,Math.min(macro.steps.size(),scroll+((int)e.y()-timelineTop+rowHeight/2)/rowHeight));return true;
        }return false;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if(drag>=0) {if(drop!=drag && drop!=drag+1) {checkpoint();Step s=macro.steps.remove(drag);int to=drop>drag?drop-1:drop;macro.steps.add(to,s);selected=to;UiSounds.tick();}drag=-1;drop=-1;return true;}return false;
    }
    private MouseButtonEvent scaled(MouseButtonEvent e) {return new MouseButtonEvent(e.x()/uiScale,e.y()/uiScale,e.buttonInfo());}
    public float uiScale() {return uiScale;}
    @Override public void removed() {UiSounds.close();}
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy) {
        if(choices!=null){choiceScroll-=(int)Math.signum(sy)*3;return true;}
        if(promptTitle!=null||capture!=null)return true;
        if(picker)pickerScroll-=(int)Math.signum(sy)*3;else scroll=Math.max(0,scroll-(int)Math.signum(sy)*3);return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if(e.key()==GLFW.GLFW_KEY_ESCAPE) {
            if(choices!=null){choices=null;return true;}
            if(capture!=null){capture=null;return true;}if(promptTitle!=null){promptTitle=null;return true;}
            if(picker||menu){picker=false;menu=false;return true;}onClose();return true;
        }
        if(capture!=null) {if((!captureMouse||captureAny) && e.key()>=32){BiConsumer<Boolean,Integer> action=capture;capture=null;action.accept(false,e.key());}return true;}
        if(choices!=null)return true;
        if(promptTitle!=null) {
            if(e.key()==GLFW.GLFW_KEY_ENTER||e.key()==GLFW.GLFW_KEY_KP_ENTER)submitPrompt();
            else if(e.key()==GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty())input=input.substring(0,input.offsetByCodePoints(input.length(),-1));
            else if(e.key()==GLFW.GLFW_KEY_V && (e.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)input+=minecraft.keyboardHandler.getClipboard();
            else if(e.key()==GLFW.GLFW_KEY_A && (e.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)input="";
            return true;
        }
        boolean ctrl=(e.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0;
        if(ctrl && e.key()==GLFW.GLFW_KEY_Z)undo();else if(ctrl && e.key()==GLFW.GLFW_KEY_Y)redo();else if(ctrl&&e.key()==GLFW.GLFW_KEY_S)save();
        else if(tab==0 && e.key()==GLFW.GLFW_KEY_DELETE && selected>=0)remove(selected);
        else if(tab==0 && e.key()==GLFW.GLFW_KEY_ENTER && selected>=0)edit(selected);
        else if(e.key()==GLFW.GLFW_KEY_DOWN)scroll++;else if(e.key()==GLFW.GLFW_KEY_UP)scroll=Math.max(0,scroll-1);
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) {if(promptTitle!=null && e.isAllowedChatCharacter() && input.length()<4096){input+=e.codepointAsString();return true;}return false;}
    @Override public void onClose(){
        save();
        if(app.store.error.isEmpty())minecraft.setScreen(null);
        else ask("Save failed. Type CLOSE to leave without saving","",v->{if(!v.equals("CLOSE"))throw new IllegalArgumentException("Type CLOSE or cancel to continue editing");minecraft.setScreen(null);});
    }
}

package dev.fressp.macros;

import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import static dev.fressp.macros.Model.*;

public class ClientIntegrationTest implements FabricClientGameTest {
    public static final List<Integer> clickSlots=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context) {
        context.runOnClient(mc->mc.getWindow().setWindowed(1280,720));
        context.waitFor(mc->mc.getWindow().getWidth()>=1280&&mc.getWindow().getHeight()>=720);
        context.waitTicks(2);
        var mod=FabricLoader.getInstance().getModContainer("journeymap").orElseThrow();
        String icon=mod.getMetadata().getIconPath(64).orElseThrow();
        check(icon.equals("assets/journeymap/icon.png")&&mod.findPath(icon).isPresent(),"User-supplied mod icon must be present under the journeymap ID");
        context.getInput().pressKey(344);
        context.runOnClient(mc->check(!(mc.screen instanceof MacroScreen),"Right Shift must no longer open the editor"));
        context.getInput().pressKey(269);
        context.waitForScreen(MacroScreen.class);
        context.runOnClient(mc->{MacroScreen screen=(MacroScreen)mc.screen;check(screen.screenX(0)>0&&screen.screenY(0)>0&&screen.screenX(696)<mc.getWindow().getGuiScaledWidth()&&screen.screenY(350)<mc.getWindow().getGuiScaledHeight(),"Glass window must leave visible margins around all four sides");});
        context.runOnClient(mc->check(Arrays.stream(mc.options.keyMappings).noneMatch(k->k.getName().toLowerCase(Locale.ROOT).contains("macro")),"Macro shortcuts must stay out of Minecraft Controls"));
        context.takeScreenshot("macro-editor-empty");
        context.getInput().pressKey(256);
        try(var world=context.worldBuilder().create()) {
            context.runOnClient(mc->{mc.setScreen(null);mc.mouseHandler.grabMouse();});
            context.waitFor(mc->MacrosClient.INSTANCE.allowed());
            context.runOnClient(mc->{
                MacrosClient app=MacrosClient.INSTANCE;
                Macro m=new Macro();m.name="1 ms slot / click ordering";
                m.steps.add(new Step(Type.KEY,51,true,0));m.steps.add(new Step(Type.KEY,51,false,0));
                m.steps.add(new Step(Type.MOUSE,0,true,0));m.steps.add(new Step(Type.MOUSE,0,false,0));
                m.steps.add(new Step(Type.DELAY,0,false,1));
                m.steps.add(new Step(Type.KEY,49,true,0));m.steps.add(new Step(Type.KEY,49,false,0));
                m.steps.add(new Step(Type.MOUSE,0,true,0));m.steps.add(new Step(Type.MOUSE,0,false,0));
                app.store.config.macros.add(m);clickSlots.clear();
                app.playback.start("order",m,false,0);app.playback.pump(1_000_000);
                check(clickSlots.equals(List.of(2,0)),"Expected clicks with slots 3 then 1, got "+clickSlots);
                check(mc.player.getInventory().getSelectedSlot()==0,"Final selected slot must be 1");
                var oldKey=InputConstants.getKey(mc.options.keyHotbarSlots[2].saveString());
                mc.options.keyHotbarSlots[2].setKey(InputConstants.Type.KEYSYM.getOrCreate(90));KeyMapping.resetMapping();
                Macro remapped=new Macro();remapped.steps.add(new Step(Type.KEY,90,true,0));remapped.steps.add(new Step(Type.KEY,90,false,0));
                app.playback.start("remap",remapped,false,0);app.playback.pump(0);
                check(mc.player.getInventory().getSelectedSlot()==2,"Raw Z must honor remapped slot 3 control");
                mc.options.keyHotbarSlots[2].setKey(oldKey);KeyMapping.resetMapping();
                Macro held=new Macro();held.name="Held W";held.steps.add(new Step(Type.KEY,87,true,0));held.steps.add(new Step(Type.DELAY,0,false,100000));
                app.store.config.macros.add(held);
                Bind b=new Bind();b.macroId=held.id;b.code=72;b.mode=Mode.HELD;app.store.active().binds.add(b);
                app.input(false,72,1);app.playback.pump(System.nanoTime());check(mc.options.keyUp.isDown(),"Held mode must hold W");
                app.input(false,72,0);check(!mc.options.keyUp.isDown()&&app.playback.size()==0,"Trigger release must release W");
                b.mode=Mode.TOGGLE;app.input(false,72,1);app.input(false,72,0);app.playback.pump(System.nanoTime());
                check(mc.options.keyUp.isDown(),"Toggle must stay held after trigger release");
                app.input(false,72,1);app.input(false,72,0);check(!mc.options.keyUp.isDown(),"Second toggle press must release W");
                b.mode=Mode.ONCE;app.input(false,72,1);app.input(false,72,0);app.playback.pump(System.nanoTime());
                check(mc.options.keyUp.isDown(),"Once must continue after trigger release");
                app.playback.pump(System.nanoTime()+101_000_000_000L);check(!mc.options.keyUp.isDown()&&app.playback.size()==0,"Once must finish and release");
                app.playback.start("focus",held,true,System.nanoTime());app.playback.pump(System.nanoTime());mc.setWindowActive(false);
                check(!mc.options.keyUp.isDown()&&app.playback.size()==0,"Focus loss must stop and release");mc.setWindowActive(true);
                app.playback.start("chat",held,true,System.nanoTime());app.playback.pump(System.nanoTime());
                mc.setScreen(new ChatScreen("",false));check(!mc.options.keyUp.isDown()&&app.playback.size()==0,"Chat must stop and release");
                mc.setScreen(null);mc.mouseHandler.grabMouse();
                app.playback.start("panic",held,true,System.nanoTime());app.playback.pump(System.nanoTime());
                app.input(false,87,1);app.input(false,298,1);app.input(false,298,0);app.input(false,87,0);
                check(!mc.options.keyUp.isDown()&&app.playback.size()==0,"Panic must stop and release");
                Profile a=app.store.active(),p=new Profile();p.name="AFK";app.store.config.profiles.add(p);
                Switch s=new Switch();s.code=74;s.first=a.id;s.second=p.id;app.store.config.switches.add(s);
                app.input(false,74,1);app.input(false,74,0);check(app.store.active()==p,"First switch must select AFK");
                app.input(false,74,1);app.input(false,74,0);check(app.store.active()==a,"Second switch must select Default");
                b.mouse=true;b.code=3;b.mode=Mode.HELD;app.input(true,3,1);app.playback.pump(System.nanoTime());
                check(mc.options.keyUp.isDown(),"Mouse 4 bind must start");app.input(true,3,0);check(!mc.options.keyUp.isDown(),"Mouse 4 release must stop");
                b.code=4;app.input(true,4,1);app.playback.pump(System.nanoTime());check(mc.options.keyUp.isDown(),"Mouse 5 bind must start");app.input(true,4,0);check(!mc.options.keyUp.isDown(),"Mouse 5 release must stop");
                Macro self=new Macro();self.steps.add(new Step(Type.MOUSE,4,true,0));self.steps.add(new Step(Type.DELAY,0,false,1000));
                app.playback.start("self",self,true,System.nanoTime());app.playback.pump(System.nanoTime());
                check(app.playback.size()==1,"Synthetic input must not trigger other macros");app.playback.stopAll();
                app.store.config.selectedMacro=m.id;app.store.save();
                Store reloaded=new Store(app.store.dir);check(reloaded.config.macros.size()==app.store.config.macros.size(),"Macros must survive JSON reload");
                check(reloaded.active().binds.getFirst().code==4&&reloaded.config.switches.size()==1,"Binds and profile keys must persist");
                app.openEditor();
            });
            context.waitForScreen(MacroScreen.class);
            context.takeScreenshot("macro-editor-populated");
            context.runOnClient(mc->{
                MacrosClient app=MacrosClient.INSTANCE;
                String id=app.store.config.selectedMacro;int before=app.store.macro(id).steps.size();
                MacroScreen screen=(MacroScreen)mc.screen;
                mc.screen.mouseClicked(new MouseButtonEvent(screen.screenX(50),screen.screenY(212),new MouseButtonInfo(0,0)),false);
                check(app.store.macro(id).steps.size()==before+1,"Scaled Delay button must add a timeline row");
                mc.screen.keyPressed(new KeyEvent(90,0,2));check(app.store.macro(id).steps.size()==before,"Undo must restore timeline after scaled click");
                mc.screen.keyPressed(new KeyEvent(89,0,2));check(app.store.macro(id).steps.size()==before+1,"Redo must restore added row");
                mc.screen.keyPressed(new KeyEvent(90,0,2));
            });
            context.runOnClient(mc->{MacroScreen screen=(MacroScreen)mc.screen;mc.screen.mouseClicked(new MouseButtonEvent(screen.screenX(50),screen.screenY(156),new MouseButtonInfo(0,0)),false);});
            context.waitTick();context.takeScreenshot("key-binds");
            context.runOnClient(mc->{mc.options.guiScale().set(1);mc.resizeDisplay();});
            context.waitTick();context.takeScreenshot("key-binds-scale-1");
            context.runOnClient(mc->{MacroScreen screen=(MacroScreen)mc.screen;mc.screen.mouseClicked(new MouseButtonEvent(screen.screenX(50),screen.screenY(133),new MouseButtonInfo(0,0)),false);});
            context.waitTick();context.takeScreenshot("profiles");
            context.runOnClient(mc->{MacroScreen screen=(MacroScreen)mc.screen;mc.screen.mouseClicked(new MouseButtonEvent(screen.screenX(195),screen.screenY(62),new MouseButtonInfo(0,0)),false);});
            context.waitTick();context.takeScreenshot("profile-chooser");
            context.getInput().pressKey(256);
            context.runOnClient(mc->{mc.options.guiScale().set(2);mc.resizeDisplay();});
            context.waitTick();
            for(int mode=0;mode<3;mode++) {
                final int delayMode=mode;
                Macro recorded=new Macro();recorded.name="Recording mode "+mode;
                context.runOnClient(mc->{MacrosClient app=MacrosClient.INSTANCE;app.store.config.macros.add(recorded);app.startRecording(recorded,delayMode);});
                context.waitFor(mc->MacrosClient.INSTANCE.allowed());
                context.getInput().holdKey(65);context.waitTicks(2);context.getInput().releaseKey(65);
                context.getInput().pressKey(297);context.waitForScreen(MacroScreen.class);
                context.runOnClient(mc->{
                    check(recorded.steps.stream().anyMatch(s->s.type==Type.KEY&&s.code==65&&s.down),"Recording must capture down");
                    check(recorded.steps.stream().anyMatch(s->s.type==Type.KEY&&s.code==65&&!s.down),"Recording must capture up");
                    List<Step> delays=recorded.steps.stream().filter(s->s.type==Type.DELAY).toList();
                    if(delayMode==2)check(delays.isEmpty(),"No-delay recording must omit delays");
                    else {check(!delays.isEmpty(),"Recording must include delays");if(delayMode==1)check(delays.stream().allMatch(s->s.ms==40),"Fixed recording must use default 40 ms");}
                });
            }
            context.runOnClient(mc->{mc.screen.onClose();});
        }
    }
}

package dev.fressp.macros;

import net.minecraft.client.gui.GuiGraphics;

/** Small Minecraft-drawn glass surfaces, independent of any GUI library. */
final class GlassTheme {
    // PolyGlass Dark preset values; the shell uses OneConfig's 1391:700 proportions at half units.
    static final int ACCENT = 0xff405dff, HIGHLIGHT = 0xff8094ff;
    static final int PAGE = 0x8c16181d, SIDEBAR = 0x99121419;
    static final int TEXT = 0xffffffff, MUTED = 0xb3ffffff, BORDER = 0x14ffffff;
    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int result = 0;
        for (int shift : new int[]{0,8,16,24}) result |= Math.round((a >>> shift & 255) + ((b >>> shift & 255) - (a >>> shift & 255))*t) << shift;
        return result;
    }
    static void rounded(GuiGraphics g,int x,int y,int w,int h,int radius,int top,int bottom) {
        if(w<=0||h<=0)return;
        int r=Math.max(0,Math.min(radius,Math.min(w,h)/2));
        if(h>r*2)g.fillGradient(x,y+r,x+w,y+h-r,mix(top,bottom,r/(float)Math.max(1,h-1)),mix(top,bottom,(h-r-1)/(float)Math.max(1,h-1)));
        for(int corner=0;corner<r*2;corner++) {
            int line=corner<r?corner:h-r+(corner-r);
            double d=line<r?r-line-.5:line>=h-r?line-(h-r)+.5:0;
            int inset=d==0?0:(int)Math.ceil(r-Math.sqrt(Math.max(0,r*r-d*d)));
            g.fill(x+inset,y+line,x+w-inset,y+line+1,mix(top,bottom,line/(float)Math.max(1,h-1)));
        }
    }
    static void panel(GuiGraphics g,int x,int y,int w,int h) {
        rounded(g,x,y,w,h,8,0x6620232a,0x6620232a);
        border(g,x,y,w,h,8,BORDER);
    }
    static void button(GuiGraphics g,int x,int y,int w,int h,boolean accent,float hover,boolean pressed) {
        int fill=accent?ACCENT:mix(0x7322252c,0x9942454c,hover);
        if(pressed)fill=mix(fill,0xcc62656c,.2f);
        rounded(g,x,y,w,h,4,accent?mix(fill,0xffffffff,.15f):fill,fill);
        border(g,x,y,w,h,4,accent?0x40ffffff:mix(BORDER,0x38ffffff,hover));
    }
    static void border(GuiGraphics g,int x,int y,int w,int h,int r,int color) {
        for(int line=0;line<h;line++) {
            double d=line<r?r-line-.5:line>=h-r?line-(h-r)+.5:0;
            int inset=d==0?0:(int)Math.ceil(r-Math.sqrt(Math.max(0,r*r-d*d)));
            if(line==0||line==h-1)g.fill(x+inset,y+line,x+w-inset,y+line+1,color);
            else {g.fill(x+inset,y+line,x+inset+1,y+line+1,color);g.fill(x+w-inset-1,y+line,x+w-inset,y+line+1,color);}
        }
    }
    static void shell(GuiGraphics g,int w,int h,int sidebar) {
        for(int i=10;i>=1;i--)rounded(g,-i,h/70-i,w+2*i,h+2*i,10+i,0x03000000,0x05000000);
        g.enableScissor(0,0,sidebar,h);rounded(g,0,0,w,h,10,SIDEBAR,SIDEBAR);g.disableScissor();
        g.enableScissor(sidebar,0,w,h);rounded(g,0,0,w,h,10,PAGE,PAGE);g.disableScissor();
        border(g,0,0,w,h,10,BORDER);g.fill(sidebar,0,sidebar+1,h,BORDER);
    }
    static void icon(GuiGraphics g,Model.Type type,int x,int y,int color) {
        switch(type) {
            case KEY -> {
                rounded(g,x,y+1,13,10,2,color,color);g.fill(x+1,y+2,x+12,y+10,0xff162238);
                for(int i=0;i<3;i++)for(int j=0;j<2;j++)g.fill(x+2+i*3,y+3+j*3,x+3+i*3,y+4+j*3,color);
                g.fill(x+5,y+9,x+10,y+10,color);
            }
            case MOUSE -> {rounded(g,x+2,y,9,13,4,color,color);rounded(g,x+3,y+1,7,11,3,0xff162238,0xff162238);g.fill(x+6,y+2,x+7,y+5,color);}
            case DELAY -> {rounded(g,x,y,13,13,6,color,color);rounded(g,x+1,y+1,11,11,5,0xff162238,0xff162238);g.fill(x+6,y+3,x+7,y+7,color);g.fill(x+6,y+6,x+10,y+7,color);}
            case LOOP_START,LOOP_END -> {g.fill(x+1,y+2,x+11,y+3,color);g.fill(x+10,y+2,x+11,y+10,color);g.fill(x+2,y+10,x+11,y+11,color);g.fill(x+1,y+5,x+2,y+11,color);g.fill(x,y+4,x+4,y+5,color);}
        }
    }
    static void navIcon(GuiGraphics g,String label,int x,int y,int color) {
        switch(label) {
            case "Delay" -> icon(g,Model.Type.DELAY,x,y-1,color);
            case "Keyboard Function","Keybinds" -> icon(g,Model.Type.KEY,x,y,color);
            case "Mouse Function" -> icon(g,Model.Type.MOUSE,x,y-1,color);
            case "Loop" -> icon(g,Model.Type.LOOP_START,x,y,color);
            case "Profiles" -> {
                border(g,x+3,y,6,6,3,color);border(g,x,y+7,12,5,3,color);
            }
            case "My Macros" -> {
                border(g,x+2,y,10,9,2,color);g.fill(x,y+3,x+1,y+12,color);g.fill(x,y+11,x+9,y+12,color);
            }
            default -> {border(g,x,y,12,12,3,color);g.fill(x+3,y+4,x+9,y+5,color);g.fill(x+3,y+7,x+9,y+8,color);}
        }
    }
    private GlassTheme() { }
}

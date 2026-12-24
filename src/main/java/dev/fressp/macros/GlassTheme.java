package dev.fressp.macros;

import net.minecraft.client.gui.GuiGraphics;

/** Small Minecraft-drawn glass surfaces, independent of any GUI library. */
final class GlassTheme {
    static final int ACCENT = 0xff2b4bff, HIGHLIGHT = 0xff92b9ff;
    static final int TEXT = 0xffe2e8ff, MUTED = 0xff9daac0;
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
        rounded(g,x,y+3,w,h,8,0x30000000,0x18000000);
        rounded(g,x,y,w,h,8,0x6082a2cf,0x24405e8a);
        rounded(g,x+1,y+1,w-2,h-2,7,0xe01a2635,0xe0141d2a);
        g.fill(x+9,y+1,x+w-9,y+2,0x248cbcff);
    }
    static void button(GuiGraphics g,int x,int y,int w,int h,boolean accent,float hover,boolean pressed) {
        int border=mix(0x354e6b8f,0x906b9bff,hover);
        if(accent)border=0xa27698ff;
        rounded(g,x,y,w,h,5,border,border);
        int top=accent?0xff385bff:mix(0xc02a3a50,0xe03a5070,hover);
        int bottom=accent?0xff2442c8:mix(0xd01c293b,0xe0283b58,hover);
        if(pressed){top=mix(top,0xff94b7ff,.2f);bottom=mix(bottom,0xff0d1830,.25f);}
        rounded(g,x+1,y+1,w-2,h-2,4,top,bottom);
        if(accent||hover>.01f)g.fill(x+6,y+1,x+w-6,y+2,mix(0x006f98ff,0x609fcaff,accent?.65f:hover));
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
    private GlassTheme() { }
}

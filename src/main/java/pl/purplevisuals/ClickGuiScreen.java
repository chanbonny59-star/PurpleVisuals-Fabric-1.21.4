package pl.purplevisuals;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ClickGuiScreen extends Screen {
    private static final int PURPLE=0xFFB36BFF, DARK=0xF20C0912, PANEL=0xFF17111F, MUTED=0xFF9B8AA8;
    private ModuleCategory selected=ModuleCategory.HUD;
    private int px,py,pw=440,ph=310;
    public ClickGuiScreen(){super(Text.literal("Purple Visuals"));}
    protected void init(){px=(width-pw)/2;py=(height-ph)/2;}
    public void render(DrawContext c,int mx,int my,float delta){
        renderBackground(c,mx,my,delta);
        c.fill(0,0,width,height,0x9905000A);
        c.fill(px,py,px+pw,py+ph,DARK);
        c.fill(px,py,px+pw,py+36,0xFF21152D);
        c.fill(px,py+35,px+pw,py+37,PURPLE);
        c.drawTextWithShadow(textRenderer,Text.literal("PURPLE VISUALS"),px+14,py+13,PURPLE);
        c.drawTextWithShadow(textRenderer,Text.literal("1.21.4  •  FABRIC"),px+pw-112,py+13,MUTED);
        int sx=px+10, sy=py+49, i=0;
        for(ModuleCategory cat:ModuleCategory.values()){
            int y=sy+i*31; boolean active=cat==selected;
            c.fill(sx,y,sx+112,y+25,active?0xFF39234B:PANEL);
            if(active)c.fill(sx,y,sx+3,y+25,PURPLE);
            c.drawTextWithShadow(textRenderer,Text.literal(cat.title),sx+12,y+8,active?0xFFFFFFFF:MUTED); i++;
        }
        int cx=px+137, cy=py+50;
        c.drawTextWithShadow(textRenderer,Text.literal(selected.title+" MODULES"),cx,cy,0xFFFFFFFF);
        c.drawTextWithShadow(textRenderer,Text.literal("Click a row to toggle"),cx,cy+13,MUTED);
        int row=0;
        for(VisualModule m:ModuleManager.in(selected)){
            int y=cy+34+row*30, right=px+pw-12;
            if(y+25>py+ph-10)break;
            c.fill(cx,y,right,y+25,m.enabled?0xFF2A1A38:PANEL);
            if(m.enabled)c.fill(cx,y,cx+3,y+25,PURPLE);
            c.drawTextWithShadow(textRenderer,Text.literal(m.name),cx+10,y+4,m.enabled?0xFFFFFFFF:0xFFD8CCDF);
            String st=m.implemented?(m.enabled?"ON":"OFF"):"PLANNED";
            c.drawTextWithShadow(textRenderer,Text.literal(st),right-textRenderer.getWidth(st)-8,y+4,m.implemented?(m.enabled?PURPLE:MUTED):0xFF806F8A);
            c.drawText(textRenderer,Text.literal(m.description),cx+10,y+15,0xFF8F8299,false); row++;
        }
        c.drawTextWithShadow(textRenderer,Text.literal("RIGHT SHIFT  •  CONFIG SAVED"),px+12,py+ph-14,MUTED);
        super.render(c,mx,my,delta);
    }
    public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        int sx=px+10,sy=py+49,i=0;
        for(ModuleCategory cat:ModuleCategory.values()){
            int y=sy+i*31;
            if(mx>=sx&&mx<=sx+112&&my>=y&&my<=y+25){selected=cat;return true;} i++;
        }
        int cx=px+137,cy=py+50+34,row=0;
        for(VisualModule m:ModuleManager.in(selected)){
            int y=cy+row*30;
            if(y+25>py+ph-10)break;
            if(mx>=cx&&mx<=px+pw-12&&my>=y&&my<=y+25){m.enabled=!m.enabled;ModuleManager.save();return true;} row++;
        }
        return super.mouseClicked(mx,my,button);
    }
    public boolean shouldPause(){return false;}
}

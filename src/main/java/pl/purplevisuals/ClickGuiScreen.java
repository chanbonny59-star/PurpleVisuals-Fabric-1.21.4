package pl.purplevisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiScreen extends Screen {
    private static final int DARK=0xFF0C0912, PANEL=0xFF17111F, MUTED=0xFF9B8AA8;
    private ModuleCategory selected=ModuleCategory.HUD;
    private int px,py,pw=650,ph=480;
    private boolean waitingForBind=false;
    private int moduleScroll=0;
    private VisualModule editingModule;
    public ClickGuiScreen(){super(Text.literal("Purple Visuals"));}
    protected void init(){px=(width-pw)/2;py=(height-ph)/2;}
    @Override
    public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta){
        context.fill(0,0,width,height,0xFF05030A);
    }
    public void render(DrawContext c,int mx,int my,float delta){
        int accent=ThemeConfig.accent();
        c.fill(0,0,width,height,0xFF05030A);
        c.fill(px,py,px+pw,py+ph,DARK);
        c.fill(px,py,px+pw,py+42,0xFF21152D);
        c.fill(px,py+40,px+pw,py+43,accent);
        c.drawTextWithShadow(textRenderer,Text.literal("PURPLE VISUALS"),px+16,py+16,accent);
        c.drawTextWithShadow(textRenderer,Text.literal("THEME: "+ThemeConfig.themeName()),px+pw-145,py+16,accent);
        int sx=px+12,sy=py+56,i=0;
        for(ModuleCategory cat:ModuleCategory.values()){
            int y=sy+i*39;boolean active=cat==selected;
            c.fill(sx,y,sx+126,y+31,active?0xFF39234B:PANEL);
            if(active)c.fill(sx,y,sx+3,y+31,accent);
            c.drawTextWithShadow(textRenderer,Text.literal(cat.title),sx+13,y+11,active?0xFFFFFFFF:MUTED);i++;
        }
        int cx=px+154,cy=py+58;
        if(editingModule==null){
            c.drawTextWithShadow(textRenderer,Text.literal(selected.title+" MODULES"),cx,cy,0xFFFFFFFF);
            c.drawTextWithShadow(textRenderer,Text.literal("Left click: toggle  |  Right click: settings"),cx,cy+14,MUTED);
            int row=0;
            for(VisualModule m:ModuleManager.in(selected)){
                if(row++<moduleScroll)continue;
                int visibleRow=row-1-moduleScroll;
                int y=cy+38+visibleRow*43,right=px+pw-14;
                if(y+37>py+ph-48)break;
                c.fill(cx,y,right,y+37,m.enabled?0xFF2A1A38:PANEL);
                if(m.enabled)c.fill(cx,y,cx+3,y+37,accent);
                c.drawTextWithShadow(textRenderer,Text.literal(m.name),cx+12,y+5,m.enabled?0xFFFFFFFF:0xFFD8CCDF);
                String status=m.implemented?(m.enabled?"ON":"OFF"):"COMING SOON";
                c.drawTextWithShadow(textRenderer,Text.literal(status),right-textRenderer.getWidth(status)-10,y+6,m.implemented?(m.enabled?accent:MUTED):0xFFFFB45C);
                c.drawText(textRenderer,Text.literal(m.description),cx+12,y+21,0xFF9B8AA8,false);
            }
        } else {
            VisualModule m=editingModule;
            c.drawTextWithShadow(textRenderer,Text.literal(m.name+" SETTINGS"),cx,cy,accent);
            c.drawTextWithShadow(textRenderer,Text.literal("Right click a module to open this panel"),cx,cy+14,MUTED);
            boolean kill=m.name.equals("Kill Effect");
            boolean hit=m.name.equals("Hit Particles");
            String[] labels=kill?new String[]{"Accent color","Effect preset","Particle count","Effect size","Opacity","Duration","Animation speed","Glow halo"}:hit?new String[]{"Accent color","Particle shape","Particle count","Particle size","Opacity","Animation speed"}:new String[]{"Accent color","Effect size","Opacity","Animation speed"};
            String[] fields=kill?new String[]{"color","style","count","size","opacity","duration","speed","glow"}:hit?new String[]{"color","shape","count","size","opacity","speed"}:new String[]{"color","size","opacity","speed"};
            String[] values=kill?new String[]{new String[]{"Purple","Pink","Cyan","Lime","Gold","Red"}[ModuleSettings.colorIndex(m.name)],ModuleSettings.effectStyleName(m.name),Integer.toString(ModuleSettings.particleCount(m.name)),ModuleSettings.size(m.name)+"%",ModuleSettings.opacity(m.name)+"%",ModuleSettings.duration(m.name)+"%",ModuleSettings.speed(m.name)+"%",ModuleSettings.glow(m.name)?"ON":"OFF"}:hit?new String[]{new String[]{"Purple","Pink","Cyan","Lime","Gold","Red"}[ModuleSettings.colorIndex(m.name)],ModuleSettings.hitShapeName(m.name),Integer.toString(ModuleSettings.particleCount(m.name)),ModuleSettings.size(m.name)+"%",ModuleSettings.opacity(m.name)+"%",ModuleSettings.speed(m.name)+"%"}:new String[]{new String[]{"Purple","Pink","Cyan","Lime","Gold","Red"}[ModuleSettings.colorIndex(m.name)],ModuleSettings.size(m.name)+"%",ModuleSettings.opacity(m.name)+"%",ModuleSettings.speed(m.name)+"%"};
            for(int n=0;n<labels.length;n++){
                int step=(kill||hit)?37:54, rowHeight=(kill||hit)?31:42;
                int y=cy+43+n*step;
                c.fill(cx,y,px+pw-14,y+rowHeight,PANEL);
                if(mx>=cx&&mx<=px+pw-14&&my>=y&&my<=y+rowHeight)c.fill(cx,y,px+pw-14,y+rowHeight,0xFF2D2038);
                c.drawTextWithShadow(textRenderer,Text.literal(labels[n]),cx+12,y+5,0xFFE9E0EF);
                String value=values[n]+"  >";
                c.drawTextWithShadow(textRenderer,Text.literal(value),px+pw-24-textRenderer.getWidth(value),y+5,accent);
            }
            int resetY=cy+43+labels.length*((kill||hit)?37:54);
            c.fill(cx,resetY,px+pw-14,resetY+30,0xFF39234B);
            c.drawTextWithShadow(textRenderer,Text.literal("RESET MODULE SETTINGS"),cx+12,resetY+10,0xFFFFFFFF);
            c.drawTextWithShadow(textRenderer,Text.literal("ESC / BACK"),cx,resetY+43,MUTED);
        }
        int fy=py+ph-34;
        c.fill(px+pw-166,fy-5,px+pw-12,fy+19,waitingForBind?0xFF51316B:0xFF2A1A38);
        String bindText=waitingForBind?"PRESS A KEY":"GUI KEY: "+keyName(ModuleManager.guiKey());
        c.drawTextWithShadow(textRenderer,Text.literal(bindText),px+pw-158,fy+2,waitingForBind?0xFFFFFFFF:accent);
        c.drawTextWithShadow(textRenderer,Text.literal("HUD SCALE: "+ThemeConfig.hudScale()+"%"),px+14,fy+2,MUTED);
        c.drawTextWithShadow(textRenderer,Text.literal("OVERLAY: "+ThemeConfig.panelOpacity()+"%"),px+130,fy+2,MUTED);
        super.render(c,mx,my,delta);
    }
    private String keyName(int key){
        if(key==GLFW.GLFW_KEY_RIGHT_SHIFT)return "RIGHT SHIFT";
        if(key==GLFW.GLFW_KEY_LEFT_SHIFT)return "LEFT SHIFT";
        String name=GLFW.glfwGetKeyName(key,0);
        return name==null?"KEY "+key:name.toUpperCase();
    }
    public boolean mouseClicked(double mx,double my,int button){
        if(button==0){
            int bindX=px+pw-166,bindY=py+ph-39;
            if(my>=py+4&&my<=py+38&&mx>=px+pw-155&&mx<=px+pw-10){ThemeConfig.nextTheme();return true;}
            if(my>=bindY&&my<=py+ph-15&&mx>=px+12&&mx<=px+120){ThemeConfig.changeHudScale();return true;}
            if(my>=bindY&&my<=py+ph-15&&mx>=px+130&&mx<=px+250){ThemeConfig.changeOpacity();return true;}
            if(mx>=bindX&&mx<=px+pw-12&&my>=bindY&&my<=py+ph-15){waitingForBind=true;return true;}
        }
        if(editingModule!=null){
            if(button==1){editingModule=null;return true;}
            if(button!=0)return super.mouseClicked(mx,my,button);
            int cx=px+154,cy=py+58+43;
            boolean kill=editingModule.name.equals("Kill Effect");
            boolean hit=editingModule.name.equals("Hit Particles");
            String[] fields=kill?new String[]{"color","style","count","size","opacity","duration","speed","glow"}:hit?new String[]{"color","shape","count","size","opacity","speed"}:new String[]{"color","size","opacity","speed"};
            for(int n=0;n<fields.length;n++){
                int step=(kill||hit)?37:54, rowHeight=(kill||hit)?31:42;
                int y=cy+n*step;
                if(mx>=cx&&mx<=px+pw-14&&my>=y&&my<=y+rowHeight){ModuleSettings.cycle(editingModule.name,fields[n]);return true;}
            }
            int resetY=cy+fields.length*((kill||hit)?37:54);
            if(mx>=cx&&mx<=px+pw-14&&my>=resetY&&my<=resetY+30){ModuleSettings.reset(editingModule.name);return true;}
            return true;
        }
        if(button==1){
            int cx=px+154,cy=py+58+38,row=0;
            for(VisualModule m:ModuleManager.in(selected)){
                if(row++<moduleScroll)continue;
                int y=cy+(row-1-moduleScroll)*43;
                if(y+37>py+ph-48)break;
                if(mx>=cx&&mx<=px+pw-14&&my>=y&&my<=y+37){editingModule=m;return true;}
            }
            return super.mouseClicked(mx,my,button);
        }
        if(button!=0)return super.mouseClicked(mx,my,button);
        int sx=px+12,sy=py+56,i=0;
        for(ModuleCategory cat:ModuleCategory.values()){
            int y=sy+i*39;
            if(mx>=sx&&mx<=sx+126&&my>=y&&my<=y+31){selected=cat;moduleScroll=0;return true;}i++;
        }
        int cx=px+154,cy=py+58+38,row=0;
        for(VisualModule m:ModuleManager.in(selected)){
            if(row++<moduleScroll)continue;
            int y=cy+(row-1-moduleScroll)*43;
            if(y+37>py+ph-48)break;
            if(mx>=cx&&mx<=px+pw-14&&my>=y&&my<=y+37){
                if(m.implemented){m.enabled=!m.enabled;ModuleManager.save();}
                return true;
            }
        }
        return super.mouseClicked(mx,my,button);
    }

    @Override
    public boolean mouseScrolled(double mouseX,double mouseY,double horizontalAmount,double verticalAmount){
        if(editingModule==null && mouseX>=px+154 && mouseX<=px+pw-14 && mouseY>=py+96 && mouseY<=py+ph-48){
            int visibleRows=Math.max(1,(ph-48-96)/43+1);
            int maxScroll=Math.max(0,ModuleManager.in(selected).size()-visibleRows);
            moduleScroll=Math.max(0,Math.min(maxScroll,moduleScroll-(int)Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX,mouseY,horizontalAmount,verticalAmount);
    }
    public boolean keyPressed(int keyCode,int scanCode,int modifiers){
        if(waitingForBind){
            if(keyCode==GLFW.GLFW_KEY_ESCAPE){waitingForBind=false;return true;}
            PurpleVisualsClient.setGuiKey(keyCode);waitingForBind=false;return true;
        }
        if(keyCode==GLFW.GLFW_KEY_ESCAPE&&editingModule!=null){editingModule=null;return true;}
        if(keyCode==GLFW.GLFW_KEY_ESCAPE){close();return true;}
        return super.keyPressed(keyCode,scanCode,modifiers);
    }
    public boolean shouldPause(){return false;}
}

package src.com.busplanner.GUI;

// import gui.GuiData.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.function.IntConsumer;

/** Gantt: chờ xám, đi xe màu tuyến, đi bộ gạch chéo, thời điểm sự kiện đỏ. */
public class TimelinePanel extends JPanel implements Scrollable {
    private static final int TOP=54, ROW=44, LEFT=70;
    private List<Journey> journeys=List.of();
    private int selected=-1, simTime=-1;
    private IntConsumer onSelect=id->{};
    public TimelinePanel(){setBackground(Palette.WHITE);
    
    addMouseListener(new MouseAdapter(){
        @Override 
        public void mouseClicked(MouseEvent e){
            if(e.getY()>=TOP){int i=(e.getY()-TOP)/ROW;if(i<journeys.size())onSelect.accept(journeys.get(i).id());}}
    });}

    public void setOnSelect(IntConsumer c){onSelect=c;}

    public void setData(List<Journey> j,int selected,int simTime){
        journeys=List.copyOf(j);this.selected=selected;this.simTime=simTime;revalidate();repaint();
    }

    @Override 
    public Dimension getPreferredSize(){
        return new Dimension(540,Math.max(180,TOP+journeys.size()*ROW+30));
    }

    @Override 
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();Palette.quality(g);

        if(journeys.isEmpty()){
            g.setColor(Palette.MUTED);g.drawString("Chưa có hành trình. Hãy chạy mô phỏng.",14,28);g.dispose();return;
        }

        int min=Integer.MAX_VALUE,max=0;

        for(Journey j:journeys){
            min=Math.min(min,j.ready());max=Math.max(max,Math.max(j.ready()+600,j.arrival()));
        }

        min=min/300*300;max=(max+299)/300*300;int span=Math.max(300,max-min);double px=Math.max(100,getWidth()-LEFT-80)/(double)span;
        int step=span>3*3600?1800:span>3600?900:300;
        while(step*px<48)step*=2;
        g.setFont(Palette.SMALL);
        g.setColor(Palette.MUTED);
        g.drawString("Chờ (xám) · Đi xe (màu tuyến) · Đi bộ (gạch)",12,16);

        for(int t=min;t<=max;t+=step){
            int x=x(t,min,px);
            g.setColor(Palette.GRID);
            g.drawLine(x,TOP-7,x,TOP+journeys.size()*ROW);
            g.setColor(Palette.MUTED);
            g.drawString(Palette.time(t).substring(0,5),x-14,TOP-13);
        }

        for(int i=0;i<journeys.size();i++){
            Journey j=journeys.get(i);int y=TOP+i*ROW;
            if(j.id()==selected){
                g.setColor(Palette.SELECT);g.fillRect(0,y,getWidth(),ROW);
            }
            g.setColor(Palette.TEXT);
            g.setFont(Palette.BOLD);
            g.drawString("R"+j.id(),10,y+23);
            int cur=j.ready();int start=x(cur,min,px);
            g.fillOval(start-3,y+17,6,6);

            if(!j.served()){
                g.setColor(j.status()==Status.UNSERVED?Palette.BAD:Palette.MUTED);
                g.setFont(Palette.SMALL);
                g.drawString(j.status()==Status.PENDING?"Chưa xử lý": "Không phục vụ: "+j.reason(),start+7,y+24);continue;
            }

            for(Leg l:j.legs()){
                bar(g,cur,l.start(),min,px,y,Palette.WAIT,null,false);bar(g,l.start(),l.end(),min,px,y,l.ride()?Palette.route(l.routeId()):Palette.MUTED,l.ride()?"T"+l.tripId():null,!l.ride());cur=l.end();
            }
            g.setColor(Palette.TEXT);g.setFont(Palette.SMALL);
            g.drawString(Palette.time(j.arrival()).substring(0,5),x(j.arrival(),min,px)+5,y+24);
        }

        if(simTime>=min&&simTime<=max){
            int x=x(simTime,min,px);
            g.setColor(Palette.BAD);
            g.setStroke(new BasicStroke(2));
            g.drawLine(x,TOP-5,x,TOP+journeys.size()*ROW);
            g.setFont(Palette.SMALL);
            g.drawString(Palette.time(simTime),Math.min(x+3,getWidth()-62),TOP+journeys.size()*ROW+15);
        }
        g.dispose();
    }

    private int x(int t,int min,double px){
        return LEFT+(int)((t-min)*px);
    }

    private void bar(Graphics2D g,int a,int b,int min,double px,int y,Color color,String label,boolean hatch){
        if(b<=a)return;int x=x(a,min,px),w=Math.max(1,x(b,min,px)-x);g.setColor(color);

        if(hatch){
            Graphics2D h=(Graphics2D)g.create();h.clipRect(x,y+12,w,18);for(int k=x-18;k<x+w;k+=5)h.drawLine(k,y+30,k+18,y+12);h.dispose();g.drawRect(x,y+12,w,18);
        }else{
            g.fillRoundRect(x,y+12,w,18,5,5);
            if(label!=null){
                g.setFont(Palette.SMALL);
                if(g.getFontMetrics().stringWidth(label)+6<w){
                    g.setColor(Color.WHITE);g.drawString(label,x+3,y+25);  
                }
            }
        }
    }

    public Dimension getPreferredScrollableViewportSize(){
        return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle r,int o,int d){
        return ROW;
    }

    public int getScrollableBlockIncrement(Rectangle r,int o,int d){
        return ROW*4;
    }

    public boolean getScrollableTracksViewportWidth(){
        return getParent() instanceof JViewport && getParent().getWidth()>=getPreferredSize().width;
    }

    public boolean getScrollableTracksViewportHeight(){
        return false;
    }
}

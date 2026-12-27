package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.IntConsumer;


public class SeatPanel extends JPanel implements Scrollable {
    private static final int TOP=50, ROW=65, LEFT=114, CELL=76;
    private List<SeatRow> rows=List.of();
    private Map<Integer,String> stopNames=Map.of(); 
    private JourneyView selected; 
    private int selectedTrip=-1;
    private IntConsumer onSelect=id->{};

    public SeatPanel(){
        setBackground(Palette.WHITE);
        addMouseListener(new MouseAdapter(){
            @Override 
            public void mouseClicked(MouseEvent e){
                if(e.getY()>=TOP){
                    int i=(e.getY()-TOP)/ROW;
                    if(i<rows.size())onSelect.accept(rows.get(i).tripId());
                }
            }
        });
    }

    public void setOnSelect(IntConsumer c){
        onSelect=c;
    }
    
    public void setData(List<SeatRow> input, JourneyView j,int trip){
        selected=j;
        selectedTrip=trip;
        List<SeatRow> ordered=new ArrayList<>();
        for(SeatRow r:input)
            if(uses(r.tripId())||r.occupied().stream().anyMatch(n->n>0))ordered.add(r);ordered.sort(Comparator.comparing((SeatRow r)->!uses(r.tripId())));rows=List.copyOf(ordered);revalidate();repaint();
    }

    public void setStopNames(Map<Integer,String> names) {
        stopNames=Map.copyOf(names);
        repaint();
    }

    private String stopLabel(int id) {
        return stopNames.getOrDefault(id,"S"+id);
    }

    private boolean uses(int id){
        return selected!=null&&selected.legs().stream().anyMatch(l->l.ride()&&l.tripId()==id);
    }

    private boolean uses(int id,int segment){
        return selected!=null&&selected.legs().stream().anyMatch(l->l.ride()&&l.tripId()==id&&segment>=l.boardIdx()&&segment<l.alightIdx());
    }

    @Override 
    public Dimension getPreferredSize(){
        int n=rows.stream().mapToInt(r->r.occupied().size()).max().orElse(1);return new Dimension(Math.max(360,LEFT+n*CELL+34),Math.max(180,TOP+rows.size()*ROW+15));
    }

    @Override 
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        Palette.quality(g);g.setColor(Palette.TEXT);
        g.setFont(Palette.BOLD);
        g.drawString("Ghế đã đặt / sức chứa theo từng đoạn",12,20);
        g.setFont(Palette.SMALL);
        g.setColor(Palette.MUTED);
        g.drawString("Trống (xám) · Còn ghế (xanh/vàng) · Đầy (đỏ nhạt)",12,37);
        if(rows.isEmpty()){
            g.drawString("Chưa có chuyến nào có khách.",12,70);g.dispose();return;
        }

        for(int i=0;i<rows.size();i++){
            SeatRow r=rows.get(i);int y=TOP+i*ROW;

            if(r.tripId()==selectedTrip){
                g.setColor(Palette.SELECT);g.fillRect(0,y,getWidth(),ROW);
            }

            g.setColor(Palette.route(r.line()));
            g.fillRoundRect(8,y+7,5,29,3,3);
            g.setFont(uses(r.tripId())?Palette.BOLD:Palette.NORMAL);
            g.setColor(Palette.TEXT);
            g.drawString(stopNames.isEmpty()?"T"+r.tripId()+" · "+r.name():r.name(),18,y+20);
            g.setFont(Palette.SMALL);
            g.setColor(Palette.MUTED);
            g.drawString("Sức chứa "+r.capacity(),18,y+36);

            for(int s=0;s<r.occupied().size();s++){
                int x=LEFT+s*CELL,occ=r.occupied().get(s);
                g.setColor(Palette.load(occ,r.capacity()));
                g.fillRoundRect(x,y+6,CELL-5,28,5,5);
                g.setStroke(new BasicStroke(uses(r.tripId(),s)?2.5f:1));
                g.setColor(occ>r.capacity()?Palette.BAD:uses(r.tripId(),s)?Palette.GREEN:Palette.GRID);
                g.drawRoundRect(x,y+6,CELL-5,28,5,5);g.setFont(Palette.BOLD);
                g.setColor(Palette.TEXT);String text=occ+"/"+r.capacity();
                g.drawString(text,x+(CELL-5-g.getFontMetrics().stringWidth(text))/2,y+24);
                g.setFont(Palette.SMALL);
                g.setColor(Palette.MUTED);
                g.drawString(stopLabel(r.stops().get(s))+" → "+stopLabel(r.stops().get(s+1)),x,y+48);
            }
        }g.dispose();
    }

    public Dimension getPreferredScrollableViewportSize(){
        return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle r,int o,int d){
        return 24;
    }

    public int getScrollableBlockIncrement(Rectangle r,int o,int d){
        return ROW*3;
    }

    public boolean getScrollableTracksViewportWidth(){
        return getParent() instanceof JViewport&&getParent().getWidth()>=getPreferredSize().width;
    }

    public boolean getScrollableTracksViewportHeight(){
        return false;
    }
}

package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;

import com.busplanner.model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.IntConsumer;


public class MapPanel extends JPanel {
    private MapData data;
    private JourneyView selected;
    private List<JourneyView> journeys = List.of();
    private List<SeatRow> seats = List.of();
    private Set<Integer> affected = Set.of(), closed = Set.of();
    private Mode mode = Mode.MAP;
    private int selectedTrip = -1;
    private double zoom = 1, scaleX = 1, scaleY = 1, ox, oy, panX, panY;
    private Point drag;
    private JComponent summary;
    private final Map<Integer, Stop> stops = new HashMap<>();
    private final Map<Integer, Trip> trips = new HashMap<>();
    private IntConsumer stopClicked = id -> {};

    public MapPanel() {
        setLayout(null);
        setBackground(Palette.MAP_BG); setToolTipText("");
        setPreferredSize(new Dimension(580,320));
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int id = hit(e.getPoint()); if (id != -1) stopClicked.accept(id);
            }
        });
        addMouseWheelListener(e -> zoom(-e.getWheelRotation()));
        java.awt.event.MouseAdapter pan = new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { drag=e.getPoint(); }
            @Override public void mouseDragged(java.awt.event.MouseEvent e) {
                if(drag!=null && zoom>1){panX+=e.getX()-drag.x;panY+=e.getY()-drag.y;drag=e.getPoint();repaint();}
            }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) { drag=null; }
        };
        addMouseListener(pan); addMouseMotionListener(pan);
    }

    public void setMapData(MapData data) {
        this.data = data; stops.clear(); trips.clear(); zoom = 1; panX = panY = 0;
        if (data != null && data.network() != null) {
            for (Stop s : data.network().stops) stops.put(s.id, s);
            for (Trip t : data.network().trips) trips.put(t.id, t);
        }
        repaint();
    }

    public void setView(Mode mode, JourneyView selected, List<JourneyView> journeys, List<SeatRow> seats,
                        int selectedTrip, Set<Integer> affected, Set<Integer> closed) {
        this.mode = mode; this.selected = selected; this.journeys = List.copyOf(journeys);
        this.seats = List.copyOf(seats); this.selectedTrip = selectedTrip;
        this.affected = Set.copyOf(affected); this.closed = Set.copyOf(closed); repaint();
    }

    public void setOnStopClicked(IntConsumer c) { stopClicked = c; }

    public void zoom(int direction) { zoom = Math.max(1, Math.min(3, zoom * Math.pow(1.15, direction))); if(zoom==1)panX=panY=0; repaint(); }

    public void resetZoom() { zoom = 1; panX = panY = 0; repaint(); }

    /** The summary is a Swing child, so it remains fixed when the map is zoomed. */
    public void setSummary(JComponent summary) {
        if (this.summary != null) remove(this.summary);
        this.summary=summary;
        if (summary!=null) add(summary);
        revalidate();
        repaint();
    }

    @Override public void doLayout() {
        if (summary!=null) {
            Dimension size=summary.getPreferredSize();
            summary.setBounds(8,8,size.width,size.height);
        }
    }

    private void transform() {
        double minX = Double.POSITIVE_INFINITY, minY = minX, maxX = -minX, maxY = -minX;
        List<Point> points = new ArrayList<>();
        for (Stop s : stops.values()) points.add(new Point(s.x, s.y));
        for (Road r : data.roads()) { points.add(r.from()); points.add(r.to()); }
        for (List<Point> path : data.routePaths().values()) points.addAll(path);
        for (Point p : points) { minX = Math.min(minX,p.x); minY = Math.min(minY,p.y); maxX = Math.max(maxX,p.x); maxY = Math.max(maxY,p.y); }
        if (points.isEmpty()) return;
        double spanX=Math.max(1,maxX-minX), spanY=Math.max(1,maxY-minY);
        double left=31, right=getWidth()-31.0, top=24, bottom=getHeight()-24.0;
        // Guarantee a clear corner at the default fit, without distorting the map.
        if (summary!=null && summary.isVisible()) {
            int summaryWidth=Math.max(summary.getWidth(),summary.getPreferredSize().width);
            left=Math.max(left,8+summaryWidth+16);
        }
        double sx=Math.max(.1,(right-left)/spanX);
        double sy=Math.max(.1,(bottom-top)/spanY);
        boolean schematic=data.roads().isEmpty() && data.routePaths().isEmpty();
        double fitX=schematic?sx:Math.min(sx,sy);
        double fitY=schematic?sy:Math.min(sx,sy);
        double centerX=Math.max(left+spanX*fitX/2,
                Math.min(getWidth()/2.0,right-spanX*fitX/2));
        double centerY=getHeight()/2.0;
        scaleX=fitX*zoom; scaleY=fitY*zoom;
        ox=centerX-(minX+maxX)/2*scaleX+panX;
        oy=centerY-(minY+maxY)/2*scaleY+panY;
    }

    private Point2D point(Point p) { 
        return new Point2D.Double(ox+p.x*scaleX,oy+p.y*scaleY); 
    }

    private Point raw(int id) { 
        Stop s = stops.get(id); return s == null ? null : new Point(s.x,s.y); 
    }

    private void line(Graphics2D g,List<Point> points,Color c,float width,boolean dash) {
        if(points.size()<2) return;
        Path2D path = new Path2D.Double(); 
        Point2D p=point(points.get(0));
        path.moveTo(p.getX(),p.getY());

        for(int i=1;i<points.size();i++){
            p=point(points.get(i));path.lineTo(p.getX(),p.getY());
        }

        g.setColor(c); g.setStroke(dash ? new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,new float[]{7,5},0) : new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(path);
    }

    private List<Point> segmentPoints(String line,int from,int to) {
        Point a=raw(from),b=raw(to);if(a==null||b==null)return List.of();
        List<Point> p=data.routePaths().get(line);
        if(p!=null){int i=p.indexOf(a),j=p.indexOf(b);if(i>=0 && j>=0 && i!=j) {
            List<Point> segment = new ArrayList<>(p.subList(Math.min(i,j), Math.max(i,j)+1));
            if(i>j) Collections.reverse(segment);
            return segment;
        }}
        return List.of(a,b); // schematic fallback until actual geometry supplied
    }

    private void drawJourney(Graphics2D g, JourneyView j, Color override) {
        if(j==null || !j.served())return;
        for(LegView l:j.legs()){
            Color c=override==null?Palette.route(l.line()):override;
            List<Point> p=l.path();
            if(p.isEmpty() && l.ride()) {
                Trip t=trips.get(l.tripId()); List<Point> joined=new ArrayList<>();
                if(t!=null && l.boardIdx()>=0 && l.alightIdx()<t.stopCount())
                    for(int i=l.boardIdx();i<l.alightIdx();i++)joined.addAll(segmentPoints(l.line(),t.stops[i],t.stops[i+1]));
                p=joined;
            }
            if(p.isEmpty()){Point a=raw(l.fromStop()),b=raw(l.toStop());if(a!=null&&b!=null)p=List.of(a,b);}
            line(g,p,Color.WHITE,11,!l.ride()); line(g,p,l.ride()?c:Palette.HEADER,7,!l.ride());
        }
    }

    private void marker(Graphics2D g,int id,Color c,String label,int dy){
        Point p=raw(id);if(p==null)return;Point2D q=point(p);int x=(int)q.getX(),y=(int)q.getY();g.setColor(c);g.setStroke(new BasicStroke(3));g.drawOval(x-10,y-10,20,20);
        g.setFont(Palette.SMALL.deriveFont(Font.BOLD));
        int w=g.getFontMetrics().stringWidth(label)+12;
        int lx=Math.max(1,Math.min(getWidth()-w-1,x+12)), ly=Math.max(1,Math.min(getHeight()-19,y+(y+dy+6>getHeight()?-dy:dy)-12));
        g.fillRoundRect(lx,ly,w,18,7,7);g.setColor(Palette.WHITE);g.drawString(label,lx+6,ly+13);
    }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();Palette.quality(g);
        g.setColor(Palette.blend(Palette.MAP_BG, Palette.ROAD, .75f));
        for (int x=12; x<getWidth(); x+=24) for(int y=12; y<getHeight(); y+=24)
            g.fillOval(x,y,2,2);
        if(data==null || stops.isEmpty()) {
            g.setColor(Palette.MUTED);g.setFont(Palette.BOLD.deriveFont(16f));String s="Chưa có bản đồ";g.drawString(s,(getWidth()-g.getFontMetrics().stringWidth(s))/2,getHeight()/2-12);
            g.setFont(Palette.NORMAL);s="Chọn kịch bản và bấm Sinh thành phố.";g.drawString(s,(getWidth()-g.getFontMetrics().stringWidth(s))/2,getHeight()/2+12);g.dispose();return;
        }

        transform();
        for(Road r:data.roads()) {
            line(g,List.of(r.from(),r.to()),Palette.ROAD,8,false);
            line(g,List.of(r.from(),r.to()),Palette.WHITE,4,false);
        }
        boolean focus=mode==Mode.JOURNEYS||mode==Mode.TIMELINE||mode==Mode.SEATS||mode==Mode.EVENTS;
        for (String name : GuiAdapter.lines(data.network())) {
            Color c = Palette.route(name);
            if (focus) c = Palette.blend(c, Palette.MAP_BG, .35f);
            List<Point> path = data.routePaths().get(name);
            if (path != null && !path.isEmpty()) {
                line(g, path, Palette.WHITE, 7, false);
                line(g, path, c, 4.5f, false);
            } else {
                for (Trip t : trips.values()) if (t.line.equals(name)) {
                    List<Point> points = new ArrayList<>();
                    for (int id : t.stops) {
                        Point q = raw(id);
                        if (q != null) points.add(q);
                    }
                    line(g, points, Palette.WHITE, 7, false);
                    line(g, points, c, 4.5f, false);
                }
            }
        }

        if(mode==Mode.SEATS){for(SeatRow row:seats)if(row.tripId()==selectedTrip)for(int i=0;i<row.occupied().size();i++)line(g,segmentPoints(row.line(),row.stops().get(i),row.stops().get(i+1)),Palette.load(row.occupied().get(i),row.capacity()).darker(),6,false);}
        if(mode==Mode.EVENTS){for(JourneyView j:journeys)if(affected.contains(j.id()))drawJourney(g,j,Palette.BAD);}
        if(mode==Mode.JOURNEYS||mode==Mode.TIMELINE)drawJourney(g,selected,null);
        for(Stop s:data.network().stops){
            Point2D p=point(raw(s.id));int x=(int)p.getX(),y=(int)p.getY();
            g.setColor(closed.contains(s.id)?Palette.BAD:Palette.WHITE);g.fillOval(x-4,y-4,8,8);
            g.setColor(Palette.TEXT);g.setStroke(new BasicStroke(1));g.drawOval(x-4,y-4,8,8);
            if(closed.contains(s.id)){g.drawLine(x-5,y-5,x+5,y+5);g.drawLine(x-5,y+5,x+5,y-5);}
            if(stops.size()<=40){
                g.setFont(Palette.SMALL.deriveFont(Font.BOLD));
                String label=data.network().map == null ? s.name : "S"+s.id;
                int tw=g.getFontMetrics().stringWidth(label);
                g.setColor(Palette.MAP_BG);g.fillRoundRect(x+5,y-18,tw+6,14,5,5);
                g.setColor(Palette.TEXT);g.drawString(label,x+8,y-7);
            }
        }
        if(selected!=null&&(mode==Mode.JOURNEYS||mode==Mode.TIMELINE)){
            marker(g,selected.origin(),Palette.GREEN,"ĐI",26);marker(g,selected.destination(),Palette.BAD,"ĐẾN",26);
        }

        g.dispose();
    }

    private int hit(Point mouse){
        if(data==null||stops.isEmpty())return -1;transform();
        int best=-1;double d=12;for(Stop s:stops.values()){
            double next=point(raw(s.id)).distance(mouse);if(next<d){d=next;best=s.id;}
        } return best;
    }
    
    @Override 
    public String getToolTipText(java.awt.event.MouseEvent e){
        Stop s=stops.get(hit(e.getPoint()));return s==null?null:s.name+" (ID "+s.id+")";
    }
}
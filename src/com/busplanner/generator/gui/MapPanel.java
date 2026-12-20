package src.com.busplanner.generator.gui;

import src.com.busplanner.generator.gui.model.*;
import src.com.busplanner.generator.gui.model.Journey;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.IntConsumer;


public class MapPanel extends JPanel {
    private MapData data;
    private Journey selected;
    private List<Journey> journeys = List.of();
    private List<SeatRow> seats = List.of();
    private Set<Integer> affected = Set.of(), closed = Set.of();
    private Mode mode = Mode.MAP;
    private int selectedTrip = -1;
    private double zoom = 1, scale = 1, ox, oy, panX, panY;
    private Point drag;
    private final Map<Integer, Stop> stops = new HashMap<>();
    private final Map<Integer, Trip> trips = new HashMap<>();
    private final Map<Integer, Route> routes = new HashMap<>();
    private IntConsumer stopClicked = id -> {};

    public MapPanel() {
        setBackground(Palette.BG); setToolTipText("");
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

    this.data = data;

    stops.clear();
    trips.clear();
    routes.clear();

    zoom = 1;
    panX = panY = 0;

    if (data != null && data.network() != null) {

        for (Stop s : data.network().getStops()) {
            stops.put(s.getStopId(), s);
        }

        for (Trip t : data.network().getTrips()) {
            trips.put(t.getTripId(), t);
        }

        for (Route r : data.network().getRoutes()) {
            routes.put(r.getRouteId(), r);
        }
    }

    repaint();
    }

    public void setView(Mode mode, Journey selected, List<Journey> journeys, List<SeatRow> seats,
                        int selectedTrip, Set<Integer> affected, Set<Integer> closed) {
        this.mode = mode; this.selected = selected; this.journeys = List.copyOf(journeys);
        this.seats = List.copyOf(seats); this.selectedTrip = selectedTrip;
        this.affected = Set.copyOf(affected); this.closed = Set.copyOf(closed); repaint();
    }

    public void setOnStopClicked(IntConsumer c) { 
        stopClicked = c; 
    }

    public void zoom(int direction) { 
        zoom = Math.max(1, Math.min(3, zoom * Math.pow(1.15, direction))); if(zoom==1)panX=panY=0; repaint(); 
    }

    private void transform() {
        double minX = Double.POSITIVE_INFINITY, minY = minX, maxX = -minX, maxY = -minX;
        List<Point> points = new ArrayList<>();
        for (Stop s : stops.values()) points.add(new Point(s.getX(), s.getY()));
        for (Road r : data.roads()) { points.add(r.from()); points.add(r.to()); }
        for (List<Point> path : data.routePaths().values()) points.addAll(path);
        for (Point p : points) { minX = Math.min(minX,p.x); minY = Math.min(minY,p.y); maxX = Math.max(maxX,p.x); maxY = Math.max(maxY,p.y); }
        if (points.isEmpty()) return;
        scale = Math.max(0.1, Math.min((getWidth()-90.0)/Math.max(1,maxX-minX), (getHeight()-100.0)/Math.max(1,maxY-minY))) * zoom;
        ox = getWidth()/2.0 - (minX+maxX)/2*scale; oy = getHeight()/2.0 - (minY+maxY)/2*scale; ox+=panX; oy+=panY;
    }

    private Point2D point(Point p) { 
        return new Point2D.Double(ox+p.x*scale,oy+p.y*scale); 
    }

    private Point raw(int id) { 
        Stop s = stops.get(id); return s == null ? null : new Point(s.getX(),s.getY()); 
    }

    private List<Point> routePoints(Route r) {
        List<Point> p = data.routePaths().get(r.getRouteId());
        if (p != null && !p.isEmpty()) return p;
        List<Point> out = new ArrayList<>(); for (int id:r.getStopIds()) { Point q=raw(id); if(q!=null)out.add(q); } return out;
    }

    private void line(Graphics2D g,List<Point> points,Color c,float width,boolean dash) {
        if(points.size()<2)return;
        Path2D path = new Path2D.Double(); Point2D p=point(points.get(0));path.moveTo(p.getX(),p.getY());
        for(int i=1;i<points.size();i++){p=point(points.get(i));path.lineTo(p.getX(),p.getY());}
        g.setColor(c); g.setStroke(dash ? new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,new float[]{7,5},0) : new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(path);
    }

    private List<Point> segmentPoints(int routeId,int from,int to) {
        Point a=raw(from),b=raw(to);if(a==null||b==null)return List.of();
        List<Point> p=data.routePaths().get(routeId);
        if(p!=null){int i=p.indexOf(a),j=p.indexOf(b);if(i>=0&&j>i)return p.subList(i,j+1);}
        return List.of(a,b); // schematic fallback until actual geometry supplied
    }

    private void drawJourney(Graphics2D g, Journey j, Color override) {
        if(j==null || !j.served())return;
        for(Leg l:j.legs()){
            Color c=override==null?Palette.route(l.routeId()):override;
            List<Point> p=l.path();
            if(p.isEmpty() && l.ride()) {
                Trip t=trips.get(l.tripId()); List<Point> joined=new ArrayList<>();
                if(t!=null && l.boardIdx()>=0 && l.alightIdx()<t.getStopTimes().size())
                    for(int i=l.boardIdx();i<l.alightIdx();i++) {
                    joined.addAll(segmentPoints(l.routeId(),t.getStopTimes().get(i).getStopId(),t.getStopTimes().get(i+1).getStopId()));
                    p=joined;
                    }
            }
            if(p.isEmpty()){
                Point a=raw(l.fromStop()),b=raw(l.toStop());if(a!=null&&b!=null)p=List.of(a,b);}
            line(g,p,Color.WHITE,8,!l.ride()); line(g,p,l.ride()?c:Palette.HEADER,4.5f,!l.ride());
        }
    }

    private void marker(Graphics2D g,int id,Color c,String label,int dy){
        Point p=raw(id);if(p==null)return;Point2D q=point(p);int x=(int)q.getX(),y=(int)q.getY();g.setColor(c);g.setStroke(new BasicStroke(3));g.drawOval(x-10,y-10,20,20);g.setFont(Palette.BOLD);g.drawString(label,x+12,y+dy);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();Palette.quality(g);
        if(data==null || stops.isEmpty()) {
            g.setColor(Palette.MUTED);g.setFont(Palette.BOLD.deriveFont(16f));String s="Chưa có bản đồ";g.drawString(s,(getWidth()-g.getFontMetrics().stringWidth(s))/2,getHeight()/2-12);
            g.setFont(Palette.NORMAL);s="Chọn kịch bản và bấm Sinh thành phố.";g.drawString(s,(getWidth()-g.getFontMetrics().stringWidth(s))/2,getHeight()/2+12);g.dispose();return;
        }
        transform();
        for(Road r:data.roads())line(g,List.of(r.from(),r.to()),Palette.ROAD,7,false);
        boolean focus=mode==Mode.JOURNEYS||mode==Mode.TIMELINE||mode==Mode.SEATS||mode==Mode.EVENTS;
        for(Route r: data.network().getRoutes()){
            Color c=Palette.route(r.getRouteId());if(focus)c=new Color(c.getRed(),c.getGreen(),c.getBlue(),100);
            line(g,routePoints(r),c,3.5f,false);
        }
        if(mode==Mode.SEATS){for(SeatRow row:seats)if(row.tripId()==selectedTrip)for(int i=0;i<row.occupied().size();i++)line(g,segmentPoints(row.routeId(),row.stops().get(i),row.stops().get(i+1)),Palette.load(row.occupied().get(i),row.capacity()).darker(),6,false);}
        if(mode==Mode.EVENTS){for(Journey j:journeys)if(affected.contains(j.id()))drawJourney(g,j,Palette.BAD);}
        if(mode==Mode.JOURNEYS||mode==Mode.TIMELINE)drawJourney(g,selected,null);
        for(Stop s:data.network().getStops()){
            Point2D p=point(raw(s.getStopId()));int x=(int)p.getX(),y=(int)p.getY();
            g.setColor(closed.contains(s.getStopId())?Palette.BAD:Palette.WHITE);g.fillOval(x-4,y-4,8,8);
            g.setColor(Palette.TEXT);g.setStroke(new BasicStroke(1));g.drawOval(x-4,y-4,8,8);
            if(closed.contains(s.getStopId())){g.drawLine(x-5,y-5,x+5,y+5);g.drawLine(x-5,y+5,x+5,y-5);}
            if(stops.size()<=40){g.setFont(Palette.SMALL);g.drawString(s.getStopName(),x+6,y-6);}
        }
        if(selected!=null&&(mode==Mode.JOURNEYS||mode==Mode.TIMELINE)){
            marker(g,selected.origin(),Palette.GREEN,"ĐI",-14);marker(g,selected.destination(),Palette.BAD,"ĐẾN",19);
        }

        g.setFont(Palette.BOLD);
        g.setColor(Palette.HEADER);
        String label=switch(mode){case MAP->"Mạng lưới";case JOURNEYS->"Hành trình đang chọn";case TIMELINE->"Hành trình trên dòng thời gian";case SEATS->"Mức chiếm ghế của chuyến đang chọn";case EVENTS->"Trạm đóng / hành trình bị ảnh hưởng";case COMPARE->"Mạng lưới chung để so sánh";};
        g.drawString(label,14,22);g.dispose();
    }

    private int hit(Point mouse){
        if(data==null||stops.isEmpty())return -1;transform();
        int best=-1;double d=12;for(Stop s:stops.values()){
            double next=point(raw(s.getStopId())).distance(mouse);if(next<d){d=next;best=s.getStopId();}
        }return best;
    }
    
    @Override 
    public String getToolTipText(java.awt.event.MouseEvent e){
        Stop s=stops.get(hit(e.getPoint()));return s==null?null:s.getStopName()+" (ID "+s.getStopId()+")";
    }
}

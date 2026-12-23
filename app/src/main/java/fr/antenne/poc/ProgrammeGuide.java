package fr.antenne.poc;

import java.io.*;
import java.net.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.util.*;
import java.util.zip.GZIPInputStream;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** XMLTV metadata only. Never resolves media streams or external XML entities. */
public final class ProgrammeGuide {
    private static final int MAX_XML = 12 * 1024 * 1024;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuuMMddHHmmss Z", Locale.ROOT);
    public static final class Programme {
        public final String title, image, category, description;
        public final long start, end;
        Programme(String title, String image, String category, String description, long start, long end) {
            this.title=title; this.image=image; this.category=category; this.description=description; this.start=start; this.end=end;
        }
        public int progress(long now) {
            return (int)Math.max(0, Math.min(100, 100.0 * (now-start)/(end-start)));
        }
        public boolean current(long now) { return start <= now && now < end; }
    }
    private static final class Station {
        String logo;
        final List<String> names = new ArrayList<>();
    }
    private final Map<String, Station> stations = new HashMap<>();
    private final Map<String, List<Programme>> programmes = new HashMap<>();
    static String normalized(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFD).replaceAll("\\p{M}","")
            .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
    }
    private String idFor(String name) {
        String key = normalized(name);
        // Explicit aliases checked against the public TNT channel list.
        switch(key) {
            case "lcppublicsenat": key="lcp"; break;
            case "lequipe": key="lachainelequipe"; break;
        }
        String found = null;
        for (Map.Entry<String,Station> item : stations.entrySet()) {
            for (String alias : item.getValue().names) if (key.equals(normalized(alias))) {
                if (found != null && !found.equals(item.getKey())) return null; // ambiguous
                found=item.getKey(); break;
            }
        }
        return found;
    }
    public String logo(String name) { Station s=stations.get(idFor(name)); return s==null?null:s.logo; }
    public Programme current(String name,long now) {
        List<Programme> list=programmes.get(idFor(name));
        if(list!=null) for(Programme p:list) if(p.current(now)) return p;
        return null;
    }
    public Programme next(String name,long now) {
        List<Programme> list=programmes.get(idFor(name)); Programme next=null;
        if(list!=null) for(Programme p:list) if(p.start>now && (next==null||p.start<next.start)) next=p;
        return next;
    }
    static long time(String v) {
        if(v==null) return -1;
        try { return OffsetDateTime.parse(v.trim(),DATE).toInstant().toEpochMilli(); }
        catch(Exception e) { return -1; }
    }
    static String image(String url) { return Source.https(url)?url:null; }
    public static ProgrammeGuide parse(InputStream input) throws Exception {
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192]; int n,total=0;
        while((n=input.read(buffer))!=-1) {
            total+=n; if(total>MAX_XML) throw new IOException("Guide trop volumineux");
            data.write(buffer,0,n);
        }
        // XMLTV often declares an external DTD; remove that exact harmless form, reject others.
        String xml=data.toString("UTF-8");
        xml=xml.replaceFirst("(?is)<!DOCTYPE\\s+tv\\s+SYSTEM\\s+['\"]xmltv\\.dtd['\"]\\s*>","");
        if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))
            throw new IOException("DTD ou entité interdite");
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(false);
        XMLReader reader=factory.newSAXParser().getXMLReader();
        reader.setEntityResolver((publicId,systemId)->{throw new SAXException("Entité externe interdite");});
        ProgrammeGuide guide=new ProgrammeGuide();
        reader.setContentHandler(new DefaultHandler(){
            String id,title,art,field,category,description; Station station;
            long start,end; int depth=0,fieldDepth=0,count=0;
            final StringBuilder content=new StringBuilder();
            @Override public void startElement(String uri,String local,String tag,Attributes a) throws SAXException {
                if(++depth>32) throw new SAXException("XML trop profond");
                if(depth==2&&tag.equals("channel")){
                    id=a.getValue("id"); station=new Station(); title=null; art=null;
                } else if(depth==2&&tag.equals("programme")){
                    if(++count>25000) throw new SAXException("Trop de programmes");
                    station=null; id=a.getValue("channel"); title=null; art=null; category=null; description=null;
                    start=time(a.getValue("start"));end=time(a.getValue("stop"));
                } else if(depth==3&&id!=null){
                    if(tag.equals("icon")){String u=image(a.getValue("src"));if(station!=null&&station.logo==null)station.logo=u;else if(station==null&&art==null)art=u;}
                    if((station!=null&&tag.equals("display-name"))||(station==null&&(tag.equals("title")||tag.equals("category")||tag.equals("desc")))){
                        field=tag;fieldDepth=depth;content.setLength(0);
                    }
                }
            }
            @Override public void characters(char[] ch,int start,int length){
                if(field!=null&&content.length()<512)content.append(ch,start,Math.min(length,512-content.length()));
            }
            @Override public void endElement(String uri,String local,String tag){
                if(depth==fieldDepth&&tag.equals(field)){
                    String value=content.toString().trim();
                    if(station!=null&&!value.isEmpty())station.names.add(value);
                    if(station==null&&tag.equals("title")&&title==null&&!value.isEmpty())title=value;
                    if(station==null&&tag.equals("category")&&category==null&&!value.isEmpty())category=value;
                    if(station==null&&tag.equals("desc")&&description==null&&!value.isEmpty())description=value.replaceAll("\\s+"," ");
                    field=null;
                }
                if(depth==2&&tag.equals("channel")&&id!=null&&station!=null)guide.stations.put(id,station);
                if(depth==2&&tag.equals("programme")&&id!=null&&title!=null&&start>=0&&end>start){
                    List<Programme> list=guide.programmes.get(id);
                    if(list==null){list=new ArrayList<>();guide.programmes.put(id,list);}
                    list.add(new Programme(title,art,category,description,start,end));
                }
                if(depth==2){id=null;station=null;field=null;}
                depth--;
            }
        });
        reader.parse(new InputSource(new StringReader(xml)));
        return guide;
    }
    public static ProgrammeGuide fetch(String url) throws Exception {
        if(!Source.https(url))throw new IOException("HTTPS requis");
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(8000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);
        try {
            if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
            try(BufferedInputStream raw=new BufferedInputStream(c.getInputStream())){
                raw.mark(2);int a=raw.read(),b=raw.read();raw.reset();
                if(a==31&&b==139)try(GZIPInputStream zip=new GZIPInputStream(raw)){return parse(zip);}
                return parse(raw);
            }
        }finally{c.disconnect();}
    }
}

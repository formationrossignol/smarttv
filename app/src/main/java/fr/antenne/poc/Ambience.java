package fr.antenne.poc;

/** Categories describe illustrative fallback art, never a claim about a live programme. */
public final class Ambience {
    public enum Category { CINEMA, SPORT, NEWS, DOCUMENTARY, ENTERTAINMENT }
    private Ambience() {}
    public static Category classify(String category, String channel) {
        String c=ProgrammeGuide.normalized(category==null?"":category);
        if(c.contains("sport")||c.contains("football")||c.contains("rugby"))return Category.SPORT;
        if(c.contains("news")||c.contains("journal")||c.contains("actualite")||c.contains("information"))return Category.NEWS;
        if(c.contains("film")||c.contains("cinema")||c.contains("fiction")||c.contains("serie"))return Category.CINEMA;
        if(c.contains("divertissement")||c.contains("musique")||c.contains("entertainment")||c.contains("jeu"))return Category.ENTERTAINMENT;
        if(c.contains("documentaire")||c.contains("documentary")||c.contains("nature"))return Category.DOCUMENTARY;
        String n=ProgrammeGuide.normalized(channel==null?"":channel);
        if(n.equals("lequipe"))return Category.SPORT;
        if(n.equals("bfmtv")||n.equals("cnews")||n.equals("lci")||n.equals("franceinfo")||n.equals("france24"))return Category.NEWS;
        if(n.equals("tf1seriesfilms"))return Category.CINEMA;
        if(n.equals("w9")||n.equals("cstar")||n.equals("gulli"))return Category.ENTERTAINMENT;
        return Category.DOCUMENTARY;
    }
}

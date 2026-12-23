package fr.antenne.poc;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
public final class GuideTest {
 public static void main(String[] args) throws Exception {
  String xml="<tv><channel id='tf1'><display-name>TF1</display-name><icon src='https://example.test/logo.png'/></channel><programme channel='tf1' start='20261223200000 +0100' stop='20261223210000 +0100'><title>Film fictif</title><category>Cinéma</category><desc>Un récit &amp; des images.\n  En ville.</desc><icon src='https://example.test/art.jpg'/></programme><programme channel='tf1' start='20261223210000 +0100' stop='20261223220000 +0100'><title>Suite</title></programme></tv>";
  ProgrammeGuide g=ProgrammeGuide.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
  long now=ProgrammeGuide.time("20261223203000 +0100");
  if(!"Cinéma".equals(g.current("TF1",now).category)||Ambience.classify(g.current("TF1",now).category,"TF1")!=Ambience.Category.CINEMA||Ambience.classify(null,"Franceinfo")!=Ambience.Category.NEWS||Ambience.classify("Sport","TF1")!=Ambience.Category.SPORT)throw new AssertionError("Catégorie");
  if(!"Un récit & des images. En ville.".equals(g.current("TF1",now).description)||g.next("TF1",now).description!=null)throw new AssertionError("Synopsis");
  if(g.current("TF1",now).progress(now)!=50||!"Suite".equals(g.next("TF1",now).title)||!g.logo("TF1").endsWith("logo.png"))throw new AssertionError();
  if(g.current("TF1",ProgrammeGuide.time("20261223220000 +0100"))!=null||g.current("M6",now)!=null)throw new AssertionError();
  if(ProgrammeGuide.image("http://x.test/logo")!=null||ProgrammeGuide.time("bad")!=-1)throw new AssertionError();
  try{ProgrammeGuide.parse(new ByteArrayInputStream("<!DOCTYPE tv [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><tv/>".getBytes(StandardCharsets.UTF_8)));throw new AssertionError();}catch(java.io.IOException expected){}
  System.out.println("Guide: schedule, progress, next, logos, missing data and XXE checks passed");
 }
}

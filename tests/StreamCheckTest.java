package fr.antenne.poc;
public final class StreamCheckTest {
    public static void main(String[] args){
        assertThat(StreamCheck.passed(true,45000,1050,false,false,1080,true));
        assertThat(!StreamCheck.passed(false,45000,1050,false,false,1080,true));
        assertThat(!StreamCheck.passed(true,39999,1050,false,false,1080,true));
        assertThat(!StreamCheck.passed(true,45000,299,false,false,1080,true));
        assertThat(!StreamCheck.passed(true,45000,1050,true,false,1080,false));
        assertThat(StreamCheck.passed(true,45000,1050,true,true,720,false));
        assertThat(!StreamCheck.passed(true,45000,1050,false,false,720,true));
        System.out.println("Stream check policy: OK");
    }
    private static void assertThat(boolean result){if(!result)throw new AssertionError();}
}

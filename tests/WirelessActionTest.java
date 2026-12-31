package dev.vlad.paperhome;

public final class WirelessActionTest {
    public static void main(String[] args){
        var action=new WirelessAction();
        // A checked switch, even on a lagging settings page, must never be tapped.
        assert !action.enable(1,false,false);
        assert !action.enable(-1,false,false);
        assert !action.enable(0,true,false);
        assert !action.enable(0,false,true);
        assert action.enable(0,false,false);
        assert !action.enable(0,false,false);
        assert !action.enable(1,true,true);
        System.out.println("PASS wireless toggle only once when confirmed off, no port and unchecked");
    }
}

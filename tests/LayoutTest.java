package dev.vlad.paperhome;
import java.time.*;
public class LayoutTest {
 public static void main(String[] args) {
    int row=PaperLayout.rowHeight(960,1280);
    assert row==96;
    assert PaperLayout.top(1280,row)==944;
    int panel=PaperLayout.widgetWidth(848);
    assert (panel-40)/2==380;
    assert PaperLayout.widgetWidth(560)==560;
    assert PaperLayout.widgetRow(944)==72;
    assert PaperLayout.widgetRow(624)==67;
    assert PaperLayout.widgetTop(944,432)==488;
    int landscapeTop=PaperLayout.widgetTop(624,402);
    assert landscapeTop>=180 && landscapeTop+402==624-24;
    assert PaperLayout.refresh(0,64);
    assert PaperLayout.refresh(-30,90);
    assert !PaperLayout.refresh(0,63);
    assert !PaperLayout.refresh(0,-120);
    assert !PaperLayout.refresh(-85,100);
    assert !PaperLayout.refresh(90,135);
    assert PaperLayout.date(LocalDate.of(2026,12,30)).equals("Wednesday, December 30, 2026");
    assert PaperLayout.date(LocalDate.of(2027,1,1)).equals("Friday, January 1, 2027");
    assert PaperLayout.date(LocalDate.of(2028,2,29)).equals("Tuesday, February 29, 2028");
    assert PaperLayout.batteryPercent(0,100)==0;
    assert PaperLayout.batteryPercent(79,100)==79;
    assert PaperLayout.batteryPercent(2,3)==67;
    assert PaperLayout.batteryPercent(100,100)==100;
    assert PaperLayout.batteryPercent(111,100)==100;
    assert PaperLayout.batteryPercent(-1,100)==-1;
    assert PaperLayout.batteryPercent(0,0)==-1;
    assert PaperLayout.back(45,10,320);
    assert !PaperLayout.back(40,0,300);
    assert !PaperLayout.back(70,60,320);
    assert PaperLayout.horizontal(-60,10,320);
    assert PaperLayout.horizontal(60,10,320);
    assert !PaperLayout.horizontal(56,50,320);
    assert !PaperLayout.horizontal(100,0,851);
    System.out.println("PASS compact placement, date and Back / Recents gesture boundaries");
 }
}

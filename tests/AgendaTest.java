package dev.vlad.paperhome;

import java.time.*;
public final class AgendaTest {
    public static void main(String[] args) {
        ZoneId eastern=ZoneId.of("America/New_York");
        long now=Instant.parse("2026-12-31T19:00:00Z").toEpochMilli();
        long jan1=Instant.parse("2027-01-01T00:00:00Z").toEpochMilli();
        long day=86400000L;
        Agenda model=new Agenda(now,eastern);
        model.add(now-1,now+50,false,"Started",false);
        model.add(jan1-day*2,jan1-day,true,"Old",false);
        assert model.rows.isEmpty();
        model.add(jan1,jan1+day,true,"New Year’s Day",false);
        model.add(jan1,jan1+day,true," New   Year's Day ",false);
        assert model.rows.size()==1;
        assert model.rows.get(0).date().equals("Tomorrow");
        assert model.rows.get(0).expiry()==jan1+day+5*3600000L;
        model.add(jan1,jan1+day,true,"Secret",true);
        model.add(jan1,jan1+day,true,"Confidential",true);
        assert model.rows.get(1).title().equals("Busy") && model.rows.get(2).title().equals("Busy");
        model.add(jan1+day,jan1+day+60000,false,"Call",false);
        model.add(jan1+day,jan1+day+60000,false,"Other",false);
        model.add(jan1+day,jan1+day+60000,false,"Sixth",false);
        assert model.full() && model.rows.size()==5;
        Agenda today=new Agenda(jan1+60000,eastern);
        today.add(jan1-day,jan1,true,"Today",false);
        today.add(jan1+61000,jan1+120000,false,null,false);
        assert today.rows.get(0).date().equals("Today") && today.rows.get(1).title().equals("Busy");
        assert today.rows.get(0).details("00:00").equals("Today · All day");
        assert today.rows.get(1).details("7:02 PM").equals("Today · 7:02 PM");
        assert model.rows.get(0).details("12:00 AM").equals("Tomorrow · All day");
        assert today.nextRefresh()==jan1+62000;
        System.out.println("PASS agenda dates, expiry, privacy, holiday normalization, limit and refresh");
    }
}

package com.example.aibuild.architect;
import java.util.*;
import java.util.regex.*;

/** Plain-Java, bounded architectural brief. Dimensions are width x depth x height. */
public record Design(Kind kind, Style style, int width, int depth, int height, boolean garden) {
    public enum Kind {FORT, COTTAGE, WATCHTOWER, WINTER_VILLAGE, PRISON, MUNICIPALITY, SEASIDE_VILLA, KAFANA}
    public enum Style {MEDIEVAL, ALPINE, DESERT, TUSCAN}
    private static final Pattern SIZE=Pattern.compile("(?i)(?<![\\w.-])(\\d{1,6})\\s*[x×]\\s*(\\d{1,6})\\s*[x×]\\s*(\\d{1,6})(?![\\w.-])");
    public Design {
        if(kind==null || style==null) throw new IllegalArgumentException("Choose a family and a style.");
        if(kind==Kind.MUNICIPALITY&&(width!=33||depth!=31||height!=25))throw new IllegalArgumentException("Municipality uses a fixed 33x31x25 design (W x D x H).");
        if(kind==Kind.SEASIDE_VILLA && (width!=20 || depth!=20 || height!=14))
            throw new IllegalArgumentException("The Ligurian seaside villa has a fixed 20x20x14 design; use /aibuild seaside villa.");
        if(kind==Kind.KAFANA && (width!=28 || depth!=24 || height!=12))throw new IllegalArgumentException("The Macedonian kafana is a fixed 28x24x12 design; use /aibuild kafana.");
        int mw=kind==Kind.PRISON?35:kind==Kind.WINTER_VILLAGE?53:kind==Kind.FORT?17:9;
        int md=kind==Kind.PRISON?43:mw;
        int mh=kind==Kind.PRISON?19:kind==Kind.WINTER_VILLAGE?25:kind==Kind.FORT?10:kind==Kind.COTTAGE?8:11;
        int maxw=kind==Kind.PRISON?65:kind==Kind.WATCHTOWER?33:101;
        int maxd=kind==Kind.PRISON?77:maxw, maxh=kind==Kind.PRISON?32:48;
        if(width<mw||width>maxw||depth<md||depth>maxd||height<mh||height>maxh)
            throw new IllegalArgumentException(kind+" needs width "+mw+"–"+maxw+", depth "+md+"–"+maxd+", height "+mh+"–"+maxh+" (W x D x H).");
    }
    public static Kind family(String s){
        if(s.matches(".*\\b(christmas village|christmas market|christmas tree|xmas village|xmas market|xmas tree|winter village|winter market|holiday village|holiday market)\\b.*"))
            return Kind.WINTER_VILLAGE;
        if(s.matches(".*\\b(municipality|municipal hall|municipal building|city hall|town hall|civic hall|palazzo civico)\\b.*"))return Kind.MUNICIPALITY;
        if(s.matches(".*\\b((seaside|coastal|ligurian|riviera|amalfi|italian) (vacation home|villa)|seaside (home|house)|casa del limone)\\b.*"))return Kind.SEASIDE_VILLA;
        if(s.matches(".*(?<![\\p{L}\\p{N}_])(?:kafana|kafeana|macedonian tavern|кафана|кафеана)(?![\\p{L}\\p{N}_]).*"))return Kind.KAFANA;
        if(s.matches(".*\\b(prison|penitentiary|jail|gaol)\\b.*"))return Kind.PRISON;
        if(s.matches(".*\\b(fort|fortress|castle|stronghold|keep)\\b.*"))return Kind.FORT;
        if(s.matches(".*\\b(cottage|cabin|house|lodge|chalet)\\b.*"))return Kind.COTTAGE;
        if(s.matches(".*\\b(tower|watchtower|lookout)\\b.*"))return Kind.WATCHTOWER;
        return null;
    }
    public static Design parse(String raw,Kind suggested,Style palette,Boolean planted){
        String s=raw.toLowerCase(Locale.ROOT); Kind k=family(s);
        if(k==null)k=suggested;
        if(k==null)throw new IllegalArgumentException("Choose a preset; use /aibuild help presets for the full list.");
        Style t=s.matches(".*\\b(tuscan|tuscany|italian farmhouse)\\b.*")?Style.TUSCAN:s.matches(".*\\b(desert|sandstone|oasis)\\b.*")?Style.DESERT:s.matches(".*\\b(alpine|snowy|snow|taiga)\\b.*")?Style.ALPINE:s.matches(".*\\b(medieval|stone)\\b.*")?Style.MEDIEVAL:palette==null?Style.MEDIEVAL:palette;
        if(k==Kind.WINTER_VILLAGE)t=Style.ALPINE;
        if(k==Kind.SEASIDE_VILLA)t=Style.TUSCAN;
        if(k==Kind.PRISON||k==Kind.KAFANA)t=Style.MEDIEVAL;
        if(k==Kind.MUNICIPALITY)t=Style.TUSCAN;
        int[] dims=switch(k){case FORT->new int[]{21,19,12};case COTTAGE->new int[]{13,11,10};case WATCHTOWER->new int[]{11,11,15};case WINTER_VILLAGE->new int[]{70,70,48};case PRISON->new int[]{35,43,19};case SEASIDE_VILLA->new int[]{20,20,14};case KAFANA->new int[]{28,24,12};case MUNICIPALITY->new int[]{33,31,25};};
        boolean large=s.matches(".*\\b(large|grand)\\b.*");
        if(k==Kind.PRISON&&(large||s.matches(".*\\bshowcase\\b.*")))dims=new int[]{51,63,24};
        else if(k!=Kind.MUNICIPALITY&&k!=Kind.KAFANA&&k!=Kind.SEASIDE_VILLA&&k!=Kind.WINTER_VILLAGE&&large){dims[0]+=4;dims[1]+=4;dims[2]+=2;}
        if(k==Kind.SEASIDE_VILLA)s=s.replaceAll("(?<![\\w.×x-])20\\s*[x×]\\s*20(?!\\s*[×x]|[\\w.-])","20x20x14");
        Matcher m=SIZE.matcher(s);
        if(m.find()){
            for(int i=0;i<3;i++)dims[i]=Integer.parseInt(m.group(i+1));
            if(m.find())throw new IllegalArgumentException("Specify only one width x depth x height.");
            if(s.matches(".*(?:[-+.][0-9]+|[0-9]+[.]?[0-9]*[x×][0-9]+[x×][0-9]+[x×][0-9]+).*"))throw new IllegalArgumentException("Dimensions must be three positive whole numbers.");
        } else if(s.matches(".*[0-9]\\s*[x×].*")||s.matches(".*\\b[0-9]+\\b.*"))throw new IllegalArgumentException("Supply all dimensions as width x depth x height, e.g. 21x19x12.");
        return new Design(k,t,dims[0],dims[1],dims[2],!s.matches(".*\\b(no garden|without (a )?garden|bare)\\b.*") && (s.matches(".*\\b(garden|overgrown|ivy|lush)\\b.*")||Boolean.TRUE.equals(planted)));
    }
    public String label(){return (kind==Kind.KAFANA?"Bitola kafana":kind==Kind.WINTER_VILLAGE?"Christmas village":kind==Kind.PRISON?"Stonegate Prison":kind==Kind.MUNICIPALITY?"Palazzo Civico":kind==Kind.SEASIDE_VILLA?"Ligurian seaside villa":style.name().toLowerCase(Locale.ROOT)+" "+kind.name().toLowerCase(Locale.ROOT))+" "+width+"×"+depth+"×"+height;}
}

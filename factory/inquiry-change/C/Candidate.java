import java.util.*;
import java.math.*;

// SSC1 inquiry, based on IBM GenApp (C) Copyright IBM Corp. 2011, 2020, 2021.
// SPDX-License-Identifier: EPL-2.0
public class Candidate implements Port.App {
  private record R(int off,int size,String type,int digits,int scale,String mask,int stride,int count) {
  }
  private record V(String s,BigDecimal number,boolean fill) {}
  private final Map<String,R> fields=new HashMap<>();
  private final Map<String,List<F>> maps=new HashMap<>();
  private char[] memory, defaults, startup;
  private Port.Frame frame;
  private boolean sent;
  private Port.Store db;
  private String input, context="";
  private int fuel;
  private static void gap(String msg) { throw new UnsupportedOperationException(msg); }
  private void tick() { if(--fuel<0) gap("iteration limit"); }
  private static class Leave extends RuntimeException {}
  private static class Jump extends RuntimeException { int pc; Jump(int p){pc=p;} }
  private void leave() { throw new Leave(); }
  private void jump(int pc) { throw new Jump(pc); }
  private void finish(V area,int len) {
    context=area==null?"":prefix(area.s,len);
    leave();
  }
  private void def(String name,int off,int size,String type,int digits,int scale,String mask,int stride,int count) {
    fields.put(name,new R(off,size,type,digits,scale,mask,stride,count));
  }
  private R r(String name) {
    R x=fields.get(name);
    if(x==null) gap("field "+name);
    return x;
  }
  private static String prefix(String s,int n) { return n<0 || n>=s.length()?s:s.substring(0,n); }
  private static String pad(String s,int n) { return s.length()>=n?s.substring(0,n):s+" ".repeat(n-s.length()); }
  private static String zeros(String s,int n) {
    return s.length()>n?s.substring(s.length()-n):"0".repeat(n-s.length())+s;
  }
  private static V t(String s) { return new V(s,null,false); }
  private static V number(BigDecimal x) { return new V(x.toPlainString(),x,false); }
  private static V num(String s) { return number(new BigDecimal(s)); }
  private static V n(long x) { return number(BigDecimal.valueOf(x)); }
  private static BigDecimal d(V x) {
    if(x.number!=null) return x.number;
    String s=x.s.trim();
    return s.isEmpty()?BigDecimal.ZERO:new BigDecimal(s);
  }
  private static int i(V x) { return d(x).intValue(); }
  private static int cmp(V a,V b) {
    if(a.number!=null && b.number!=null) return a.number.compareTo(b.number);
    int len=Math.max(a.s.length(),b.s.length());
    return (a.fill?a.s.repeat(len):pad(a.s,len)).compareTo(b.fill?b.s.repeat(len):pad(b.s,len));
  }
  private static boolean eq(V a,V b) { return cmp(a,b)==0; }
  private String raw(R x) { return new String(memory,x.off,x.size); }
  private void store(R x,String s) { pad(s,x.size).getChars(0,x.size,memory,x.off); }
  private V v(R x) {
    String s=raw(x);
    switch(x.type) {
      case "B": {
        long value=(byte)s.charAt(0);
        for(int k=1;k<s.length();k++) value=(value<<8)|(s.charAt(k)&255);
        BigDecimal a=BigDecimal.valueOf(value,x.scale);
        return new V(zeros(a.unscaledValue().abs().toString(),x.digits),a,false);
      }
      case "D": case "S":
        if(s.matches("[0-9]+")) return new V(s,new BigDecimal(new BigInteger(s),x.scale),false);
        return t(s);
      default: return t(s);
    }
  }
  private void put(V val,R... dest) {
    for(R x:dest) {
      if(x.type.equals("X") || x.type.equals("G")) {
        store(x,val.fill?val.s.repeat(x.size):val.s);
        continue;
      }
      if(val.fill && val.number==null) { store(x,val.s.repeat(x.size)); continue; }
      BigDecimal value=d(val);
      BigInteger u=value.setScale(x.scale,RoundingMode.DOWN).unscaledValue();
      String digits=zeros(u.abs().toString(),x.digits);
      switch(x.type) {
        case "B": {
          long b=u.longValue();
          for(int k=x.size-1;k>=0;k--){memory[x.off+k]=(char)(b&255); b>>=8;}
          break;
        }
        default: store(x,digits);
      }
    }
  }
  private void init(R... items) {
    for(R x:items) System.arraycopy(defaults,x.off,memory,x.off,x.size);
  }

  private void response(int code,R eib,R resp,R resp2) {
    put(n(code),eib);
    if(resp!=null) put(n(code),resp);
    if(resp2!=null) put(n(0),resp2);
  }
  private void select(String table,V key,R status,String[] columns,R... dest) {
    Port.Row row=db.select(table,d(key).longValueExact());
    put(n(row.code()),status);
    if(row.code()==0) for(int k=0;k<columns.length;k++) {
      String s=row.values().get(columns[k]);
      if(s==null) gap("missing column "+columns[k]);
      put(t(s),dest[k]);
    }
  }

  private record F(String name,int row,int col,int size,boolean edit,boolean ic,String initial,
                   String base,String role,String code) {}
  private void field(String map,String name,int row,int col,int size,boolean edit,boolean ic,
                     String initial,String base,String role,String code) {
    maps.computeIfAbsent(map,k->new ArrayList<>()).add(new F(name,row,col,size,edit,ic,initial,base,role,code));
  }
  private List<F> map(V name) {
    List<F> m=maps.get(name.s.trim());
    if(m==null) gap("unknown map "+name.s);
    return m;
  }
  private int receive(V name) {
    // The I and O slots overlap. Each RECEIVE starts with a fresh map.
    init(r("u2_SSMAPC1O"));
    boolean changed=false;
    for(F f:map(name)) {
      if(!f.edit) continue; // All and only the editable SSC1 fields have FSET.
      Port.Field prior=frame==null?null:frame.fields().get(f.name);
      String s=prior==null?f.initial:prior.text();
      if(f.role.equals("key")) { s=zeros(input,f.size); changed=true; }
      if(f.role.equals("action")) {
        if(f.code.isEmpty()) gap("inquiry action");
        s=f.code;
      }
      s=pad(s,f.size);
      store(r(f.base+"O"),s);
      put(n(s.stripTrailing().length()),r(f.base+"L"));
    }
    if(!changed) gap("no input field");
    return 0;
  }

  private int send(V name,boolean cursor,boolean mapOnly) {
    var values=new LinkedHashMap<String,Port.Field>();
    String target="-", initial="-";
    for(F f:map(name)) {
      R out=r(f.base+"O");
      String s=mapOnly ? f.initial : raw(out);
      if(s.chars().allMatch(ch->ch==0)) s=f.initial;
      s=prefix(s.replace('\0',' '),f.size);
      // No inquiry paragraph writes an attribute. Use the BMS protection.
      boolean edit=f.edit;
      if(f.ic) initial=f.name;
      if(cursor && i(v(r(f.base+"L")))==-1 && target.equals("-")) target=f.name;
      values.put(f.name,new Port.Field(f.row,f.col,f.size,edit,s));
    }
    frame=new Port.Frame(name.s.trim(),target.equals("-")?initial:target,Map.copyOf(values));
    sent=true;
    return 0;
  }

  // Keep the generated storage offsets. The linked programs share the
  // caller's LGCMAREA views, including the SELECT INTO destinations.
  private void define0() {
    def("u2_MSGEND",175,24,"X",0,0,"",0,1);
    def("u2_COMM-AREA",199,32500,"G",0,0,"",0,1);
    def("u2_CA-REQUEST-ID",199,6,"X",0,0,"",0,1);
    def("u2_CA-RETURN-CODE",205,2,"D",2,0,"",0,1);
    def("u2_CA-CUSTOMER-NUM",207,10,"D",10,0,"",0,1);
    def("u2_CA-REQUEST-SPECIFIC",217,32482,"X",0,0,"",0,1);
    def("u2_CA-CUSTOMER-REQUEST",217,32482,"G",0,0,"",0,1);
    def("u2_CA-FIRST-NAME",217,10,"X",0,0,"",0,1);
    def("u2_CA-LAST-NAME",227,20,"X",0,0,"",0,1);
    def("u2_CA-DOB",247,10,"X",0,0,"",0,1);
    def("u2_CA-HOUSE-NAME",257,20,"X",0,0,"",0,1);
    def("u2_CA-HOUSE-NUM",277,4,"X",0,0,"",0,1);
    def("u2_CA-POSTCODE",281,8,"X",0,0,"",0,1);
    def("u2_CA-NUM-POLICIES",289,3,"D",3,0,"",0,1);
    def("u2_CA-PHONE-MOBILE",292,20,"X",0,0,"",0,1);
    def("u2_CA-PHONE-HOME",312,20,"X",0,0,"",0,1);
    def("u2_CA-EMAIL-ADDRESS",332,100,"X",0,0,"",0,1);
    def("u2_EIBCALEN",32699,2,"B",8,0,"",0,1);
    def("u2_EIBRESP",32702,4,"B",8,0,"",0,1);
    def("u2_SQLCODE",32710,4,"B",8,0,"",0,1);
    def("u2_SSMAPC1O",32718,250,"G",0,0,"",0,1);
    def("u2_ENT1CNOL",32718,2,"B",4,0,"",0,1);
    def("u2_ENT1CNOA",32720,1,"X",0,0,"",0,1);
    def("u2_ENT1CNOC",32721,1,"X",0,0,"",0,1);
    def("u2_ENT1CNOH",32722,1,"X",0,0,"",0,1);
    def("u2_ENT1CNOO",32723,10,"X",0,0,"",0,1);
    def("u2_ENT1FNAL",32733,2,"B",4,0,"",0,1);
    def("u2_ENT1FNAA",32735,1,"X",0,0,"",0,1);
    def("u2_ENT1FNAC",32736,1,"X",0,0,"",0,1);
    def("u2_ENT1FNAH",32737,1,"X",0,0,"",0,1);
    def("u2_ENT1FNAO",32738,10,"X",0,0,"",0,1);
    def("u2_ENT1LNAL",32748,2,"B",4,0,"",0,1);
    def("u2_ENT1LNAA",32750,1,"X",0,0,"",0,1);
    def("u2_ENT1LNAC",32751,1,"X",0,0,"",0,1);
    def("u2_ENT1LNAH",32752,1,"X",0,0,"",0,1);
    def("u2_ENT1LNAO",32753,20,"X",0,0,"",0,1);
    def("u2_ENT1DOBL",32773,2,"B",4,0,"",0,1);
    def("u2_ENT1DOBA",32775,1,"X",0,0,"",0,1);
    def("u2_ENT1DOBC",32776,1,"X",0,0,"",0,1);
    def("u2_ENT1DOBH",32777,1,"X",0,0,"",0,1);
    def("u2_ENT1DOBO",32778,10,"X",0,0,"",0,1);
    def("u2_ENT1HNML",32788,2,"B",4,0,"",0,1);
    def("u2_ENT1HNMA",32790,1,"X",0,0,"",0,1);
    def("u2_ENT1HNMC",32791,1,"X",0,0,"",0,1);
    def("u2_ENT1HNMH",32792,1,"X",0,0,"",0,1);
    def("u2_ENT1HNMO",32793,20,"X",0,0,"",0,1);
    def("u2_ENT1HNOL",32813,2,"B",4,0,"",0,1);
    def("u2_ENT1HNOA",32815,1,"X",0,0,"",0,1);
    def("u2_ENT1HNOC",32816,1,"X",0,0,"",0,1);
    def("u2_ENT1HNOH",32817,1,"X",0,0,"",0,1);
    def("u2_ENT1HNOO",32818,4,"X",0,0,"",0,1);
    def("u2_ENT1HPCL",32822,2,"B",4,0,"",0,1);
    def("u2_ENT1HPCA",32824,1,"X",0,0,"",0,1);
    def("u2_ENT1HPCC",32825,1,"X",0,0,"",0,1);
    def("u2_ENT1HPCH",32826,1,"X",0,0,"",0,1);
    def("u2_ENT1HPCO",32827,8,"X",0,0,"",0,1);
    def("u2_ENT1HP1L",32835,2,"B",4,0,"",0,1);
    def("u2_ENT1HP1A",32837,1,"X",0,0,"",0,1);
    def("u2_ENT1HP1C",32838,1,"X",0,0,"",0,1);
    def("u2_ENT1HP1H",32839,1,"X",0,0,"",0,1);
    def("u2_ENT1HP1O",32840,20,"X",0,0,"",0,1);
    def("u2_ENT1HP2L",32860,2,"B",4,0,"",0,1);
    def("u2_ENT1HP2A",32862,1,"X",0,0,"",0,1);
    def("u2_ENT1HP2C",32863,1,"X",0,0,"",0,1);
    def("u2_ENT1HP2H",32864,1,"X",0,0,"",0,1);
    def("u2_ENT1HP2O",32865,20,"X",0,0,"",0,1);
    def("u2_ENT1HMOL",32885,2,"B",4,0,"",0,1);
    def("u2_ENT1HMOA",32887,1,"X",0,0,"",0,1);
    def("u2_ENT1HMOC",32888,1,"X",0,0,"",0,1);
    def("u2_ENT1HMOH",32889,1,"X",0,0,"",0,1);
    def("u2_ENT1HMOO",32890,27,"X",0,0,"",0,1);
    def("u2_ENT1OPTL",32917,2,"B",4,0,"",0,1);
    def("u2_ENT1OPTA",32919,1,"X",0,0,"",0,1);
    def("u2_ENT1OPTC",32920,1,"X",0,0,"",0,1);
    def("u2_ENT1OPTH",32921,1,"X",0,0,"",0,1);
    def("u2_ENT1OPTO",32922,1,"X",0,0,"",0,1);
    def("u2_ERRFLDL",32923,2,"B",4,0,"",0,1);
    def("u2_ERRFLDA",32925,1,"X",0,0,"",0,1);
    def("u2_ERRFLDC",32926,1,"X",0,0,"",0,1);
    def("u2_ERRFLDH",32927,1,"X",0,0,"",0,1);
    def("u2_ERRFLDO",32928,40,"X",0,0,"",0,1);
    def("u1_WS-HEADER",32968,34,"G",0,0,"",0,1);
    def("u1_WS-CALEN",33000,2,"B",4,0,"",0,1);
    def("u1_WS-CA-HEADERTRAILER-LEN",33176,2,"B",4,0,"",0,1);
    def("u1_WS-REQUIRED-CA-LEN",33178,4,"S",4,0,"",0,1);
    def("u1_WS-CUSTOMER-LEN",33182,2,"B",4,0,"",0,1);
    def("DB2-CUSTOMERNUMBER-INT",33184,4,"B",9,0,"",0,1);
  }

  private void defineMap() {
    field("SSMAPC1","ENT1CNO",4,50,10,true,true,"","u2_ENT1CNO","key","");
    field("SSMAPC1","ENT1FNA",5,50,10,true,false," ","u2_ENT1FNA","","");
    field("SSMAPC1","ENT1LNA",6,50,20,true,false," ","u2_ENT1LNA","","");
    field("SSMAPC1","ENT1DOB",7,50,10,true,false," ","u2_ENT1DOB","","");
    field("SSMAPC1","ENT1HNM",8,50,20,true,false," ","u2_ENT1HNM","","");
    field("SSMAPC1","ENT1HNO",9,50,4,true,false," ","u2_ENT1HNO","","");
    field("SSMAPC1","ENT1HPC",10,50,8,true,false," ","u2_ENT1HPC","","");
    field("SSMAPC1","ENT1HP1",11,50,20,true,false," ","u2_ENT1HP1","","");
    field("SSMAPC1","ENT1HP2",12,50,20,true,false," ","u2_ENT1HP2","","");
    field("SSMAPC1","ENT1HMO",13,50,27,true,false," ","u2_ENT1HMO","","");
    field("SSMAPC1","ENT1OPT",22,24,1,true,false," ","u2_ENT1OPT","action","1");
    field("SSMAPC1","ERRFLD",24,8,40,false,false," ","u2_ERRFLD","","");
  }

  public Candidate() {
    define0();
    defineMap();
    R last=r("DB2-CUSTOMERNUMBER-INT");
    memory=new char[last.off+last.size];
    // INITIALIZE the common area. Unset symbolic outputs remain low values.
    put(t(""),r("u2_COMM-AREA"));
    put(n(0),r("u2_CA-RETURN-CODE"),r("u2_CA-CUSTOMER-NUM"));
    defaults=memory.clone();
    put(t("Transaction ended"),r("u2_MSGEND"));
    put(n(18),r("u1_WS-CA-HEADERTRAILER-LEN"));
    put(n(72),r("u1_WS-CUSTOMER-LEN"));
    startup=memory.clone();
  }

  // LGTESTC1. OPEN stops at the first input boundary.
  private void u2_p0_MAINLINE(){
    tick();
    if ((cmp(v(r("u2_EIBCALEN")),num("0"))>0)) {
      jump(1);
    }
    init(r("u2_SSMAPC1O"));
    init(r("u2_COMM-AREA"));
    put(t("0000000000"),r("u2_ENT1CNOO"));
    response(send(t("SSMAPC1"),false,false),r("u2_EIBRESP"),null,null);
    leave();
  }

  private void u2_p1_A_GAIN(String key) {
    tick();
    if(key.equals("CLEAR")) jump(4);
    if(key.equals("PF3")) jump(3);
    response(receive(t("SSMAPC1")),r("u2_EIBRESP"),null,null);
    if ((eq(v(r("u2_ENT1OPTO")),t("1")))) {
      put(t("01ICUS"),r("u2_CA-REQUEST-ID"));
      put(v(r("u2_ENT1CNOO")),r("u2_CA-CUSTOMER-NUM"));
      u1_p0_MAINLINE();
      if ((cmp(v(r("u2_CA-RETURN-CODE")),num("0"))>0)) {
        jump(7);
      }
      put(v(r("u2_CA-FIRST-NAME")),r("u2_ENT1FNAO"));
      put(v(r("u2_CA-LAST-NAME")),r("u2_ENT1LNAO"));
      put(v(r("u2_CA-DOB")),r("u2_ENT1DOBO"));
      put(v(r("u2_CA-HOUSE-NAME")),r("u2_ENT1HNMO"));
      put(v(r("u2_CA-HOUSE-NUM")),r("u2_ENT1HNOO"));
      put(v(r("u2_CA-POSTCODE")),r("u2_ENT1HPCO"));
      put(v(r("u2_CA-PHONE-HOME")),r("u2_ENT1HP1O"));
      put(v(r("u2_CA-PHONE-MOBILE")),r("u2_ENT1HP2O"));
      put(v(r("u2_CA-EMAIL-ADDRESS")),r("u2_ENT1HMOO"));
      response(send(t("SSMAPC1"),false,false),r("u2_EIBRESP"),null,null);
      jump(2);
    }
    gap("unexpected option");
  }

  private void u2_p2_ENDIT_STARTIT(){
    tick();
    finish(v(r("u2_COMM-AREA")),-1);
  }

  private void u2_p3_ENDIT(){
    tick();
    R msg=r("u2_MSGEND");
    frame=new Port.Frame("END","-",Map.of("TEXT",new Port.Field(1,1,msg.size,false,raw(msg))));
    sent=true;
    finish(null,-1);
  }

  private void u2_p4_CLEARIT(){
    tick();
    init(r("u2_SSMAPC1O"));
    response(send(t("SSMAPC1"),false,true),r("u2_EIBRESP"),null,null);
    finish(v(r("u2_COMM-AREA")),-1);
  }

  private void u2_p7_NO_DATA(){
    tick();
    // RECEIVE carries forward the previous frame until SEND replaces it.
    put(t(""),
        r("u2_ENT1FNAO"),r("u2_ENT1LNAO"),r("u2_ENT1DOBO"),
        r("u2_ENT1HNMO"),r("u2_ENT1HNOO"),r("u2_ENT1HPCO"),
        r("u2_ENT1HP1O"),r("u2_ENT1HP2O"),r("u2_ENT1HMOO"));
    put(t("No data was returned."),r("u2_ERRFLDO"));
    jump(8);
  }

  private void u2_p8_ERROR_OUT(){
    // SEND snapshots the terminal before ERROR-OUT clears working storage.
    tick();
    response(send(t("SSMAPC1"),false,false),r("u2_EIBRESP"),null,null);
    init(r("u2_SSMAPC1O"));
    init(r("u2_COMM-AREA"));
    jump(2);
  }

  private void u2_run(String key) {
    // After the initial SEND, resume at A-GAIN. A transaction returning
    // a COMMAREA re-enters MAINLINE with a nonzero EIBCALEN.
    int pc=frame!=null && context.isEmpty() ? 1 : 0;
    try {
      while(true) {
        try {
          switch(pc++) {
            case 0: u2_p0_MAINLINE(); break;
            case 1: u2_p1_A_GAIN(key); break;
            case 2: u2_p2_ENDIT_STARTIT(); break;
            case 3: u2_p3_ENDIT(); break;
            case 4: u2_p4_CLEARIT(); break;
            case 7: u2_p7_NO_DATA(); break;
            case 8: u2_p8_ERROR_OUT(); break;
            default: gap("unexpected paragraph");
          }
        } catch(Jump j) { pc=j.pc; }
      }
    } catch(Leave end) {
      // A terminal wait or RETURN completes one Port step.
    }
  }

  // LGICUS01. Both LINKs pass the same 32500-byte area and have the
  // same length check, so one check covers both calls.
  private void u1_p0_MAINLINE(){
    tick();
    init(r("u1_WS-HEADER"));
    put(n(0),r("u2_CA-RETURN-CODE"),r("u2_CA-NUM-POLICIES"));
    put(n(r("u2_COMM-AREA").size),r("u1_WS-CALEN"));
    int required=i(v(r("u1_WS-CUSTOMER-LEN")))+i(v(r("u1_WS-CA-HEADERTRAILER-LEN")));
    put(n(required),r("u1_WS-REQUIRED-CA-LEN"));
    if(cmp(v(r("u1_WS-CALEN")),v(r("u1_WS-REQUIRED-CA-LEN")))<0) {
      put(n(98),r("u2_CA-RETURN-CODE"));
      return;
    }
    u1_p3_GET_CUSTOMER_INFO();
  }

  // LGICUS01 GET-CUSTOMER-INFO links to LGICDB01. Only the SQL key
  // becomes a binary integer. ENT1CNO retains all ten display digits.
  private void u1_p3_GET_CUSTOMER_INFO() {
    tick();
    R customer=r("DB2-CUSTOMERNUMBER-INT");
    R status=r("u2_SQLCODE");
    put(v(r("u2_CA-CUSTOMER-NUM")),customer);
    select("CUSTOMER",v(customer),status,
        new String[]{"FIRSTNAME","LASTNAME","DATEOFBIRTH","HOUSENAME","HOUSENUMBER",
                     "POSTCODE","PHONEMOBILE","PHONEHOME","EMAILADDRESS"},
        r("u2_CA-FIRST-NAME"),r("u2_CA-LAST-NAME"),r("u2_CA-DOB"),
        r("u2_CA-HOUSE-NAME"),r("u2_CA-HOUSE-NUM"),r("u2_CA-POSTCODE"),
        r("u2_CA-PHONE-MOBILE"),r("u2_CA-PHONE-HOME"),r("u2_CA-EMAIL-ADDRESS"));
    switch(i(v(status))) {
      case 0 -> put(n(0),r("u2_CA-RETURN-CODE"));
      case 100 -> put(n(1),r("u2_CA-RETURN-CODE"));
      default -> gap("unexpected SQLCODE");
    }
  }

  @Override
  public Port.Frame step(String key,String id,Port.Store store) {
    if(!key.equals("OPEN") && !key.equals("LOOKUP") && !key.equals("CLEAR") && !key.equals("PF3"))
      gap("key "+key);
    db=store;
    input=id;
    sent=false;
    memory=startup.clone();
    fuel=2000000;
    if(key.equals("OPEN")) {context="";frame=null;}
    if(!context.isEmpty()) store(r("u2_COMM-AREA"),context);
    put(n(context.length()),r("u2_EIBCALEN"));
    u2_run(key);
    if(!sent) gap("no SEND");
    return frame;
  }
}

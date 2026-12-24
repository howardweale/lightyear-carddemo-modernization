import java.util.*;
import java.math.*;
import java.time.*;
import java.nio.charset.StandardCharsets;

public class Candidate implements Port.App {
  private record R(int off,int size,String type,int digits,int scale,String mask,int stride,int count) {
    R at(int index) {
      if(index<1 || index>count) gap("subscript");
      return new R(off+(index-1)*stride,size,type,digits,scale,mask,0,1);
    }
    R cut(int index,int width) {
      if(width<0) width=size-index+1;
      if(index<1 || width<0 || index-1+width>size) gap("reference modification");
      return new R(off+index-1,width,"X",0,0,"",0,1);
    }
  }
  private record V(String s,BigDecimal number,boolean fill) {}
  private final Map<String,R> fields=new HashMap<>();
  private final Map<String,List<F>> maps=new HashMap<>();
  private final Map<String,Iterator<byte[]>> scans=new HashMap<>();
  private char[] memory, defaults, startup;
  private Port.Frame frame;
  private boolean sent;
  private Port.Store db;
  private String input, context="";
  private int fuel;
  private static void gap(String msg) { throw new UnsupportedOperationException(msg); }
  private static boolean truth(boolean b) { return b; }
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
  private static V fig(String s) { return new V(s,s.equals("0")?BigDecimal.ZERO:null,true); }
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
      case "P": {
        BigInteger value=BigInteger.ZERO;
        for(int k=0;k<s.length()*2-1;k++) {
          int digit=(s.charAt(k/2)>>(k%2==0?4:0))&15;
          if(digit>9) gap("packed digit");
          value=value.multiply(BigInteger.TEN).add(BigInteger.valueOf(digit));
        }
        int sign=s.charAt(s.length()-1)&15;
        if(sign==13 || sign==11) value=value.negate();
        return new V(zeros(value.abs().toString(),x.digits),new BigDecimal(value,x.scale),false);
      }
      case "D": case "S":
        if(s.matches("[0-9]+")) return new V(s,new BigDecimal(new BigInteger(s),x.scale),false);
        return t(s);
      default: return t(s);
    }
  }
  private static String edit(R r,BigDecimal value) {
    String digits=value.abs().setScale(r.scale,RoundingMode.DOWN).unscaledValue().toString();
    char[] out=r.mask.toCharArray();
    int j=digits.length()-1;
    boolean floating=false;
    for(int k=out.length-1;k>=0;k--) {
      char c=out[k];
      boolean repeated=k>0 && out[k-1]==c;
      if(c=='9' || c=='Z' || c=='*' || (repeated && (c=='-' || c=='+' || c=='$'))) {
        if(j>=0) out[k]=digits.charAt(j--);
        else if(c=='9') out[k]='0';
        else if(c=='Z') out[k]=' ';
        else if(c!='*') {
          out[k]=floating?' ':c=='-'?(value.signum()<0?'-':' '):c=='+'?(value.signum()<0?'-':'+'):'$';
          floating=true;
        }
      } else if(c==',' && j<0) out[k]=' ';
      else if(c=='-' || c=='+') out[k]=floating?' ':value.signum()<0?'-':c=='+'?'+':' ';
      else if(c=='$' && floating) out[k]=' ';
    }
    return new String(out);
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
        case "E": store(x,edit(x,value)); break;
        case "P": {
          String h=zeros(digits+(u.signum()<0?"D":"C"),x.size*2);
          for(int k=0;k<x.size;k++) memory[x.off+k]=(char)Integer.parseInt(h.substring(k*2,k*2+2),16);
          break;
        }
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
  private static V rounded(V a,R x) { return number(d(a).setScale(x.scale,RoundingMode.HALF_UP)); }
  private static V calc(V a,String op,V b) {
    BigDecimal p=d(a), q=d(b);
    return number(switch(op) {
      case "+" -> p.add(q);
      case "-" -> p.subtract(q);
      case "*" -> p.multiply(q);
      case "/" -> p.divide(q,20,RoundingMode.DOWN);
      case "**" -> p.pow(q.intValueExact());
      default -> throw new UnsupportedOperationException(op);
    });
  }
  private static boolean check(V a,String kind) {
    return switch(kind) {
      case "NUMERIC" -> a.number!=null || a.s.matches("[0-9]+");
      case "POSITIVE" -> d(a).signum()>0;
      case "NEGATIVE" -> d(a).signum()<0;
      case "ALPHABETIC-UPPER" -> a.s.matches("[A-Z ]+");
      case "ALPHABETIC-LOWER" -> a.s.matches("[a-z ]+");
      default -> a.s.matches("[a-zA-Z ]+");
    };
  }
  private static LocalDate date(int x) {
    if(x<16010101 || x>99991231) throw new DateTimeException("date");
    return LocalDate.of(x/10000,x/100%100,x%100);
  }
  private static V fn(String name,V... args) {
    V a=args[0];
    String s=a.s;
    switch(name) {
      case "TRIM": return t(s.trim());
      case "TRIM-LEADING": return t(s.stripLeading());
      case "TRIM-TRAILING": return t(s.stripTrailing());
      case "LENGTH": return n(s.length());
      case "REVERSE": return t(new StringBuilder(s).reverse().toString());
      case "UPPER-CASE": return t(s.toUpperCase(Locale.ROOT));
      case "LOWER-CASE": return t(s.toLowerCase(Locale.ROOT));
      case "NUMVAL": return num(s.trim());
      case "NUMVAL-C": return num(s.replace(",","").replace("$","").trim());
      case "TEST-DATE-YYYYMMDD":
        try { date(i(a)); return n(0); } catch(RuntimeException ex) {return n(1);}
      case "INTEGER-OF-DATE": return n(date(i(a)).toEpochDay()-LocalDate.of(1600,12,31).toEpochDay());
      case "DATE-OF-INTEGER": {
        LocalDate dt=LocalDate.of(1600,12,31).plusDays(i(a));
        return n(dt.getYear()*10000+dt.getMonthValue()*100+dt.getDayOfMonth());
      }
      case "ABS": return number(d(a).abs());
      case "INTEGER": return number(d(a).setScale(0,RoundingMode.FLOOR));
      case "MOD": return n(Math.floorMod(i(a),i(args[1])));
      case "MAX": case "MIN":
        for(V x:args) if(name.equals("MAX")?cmp(x,a)>0:cmp(x,a)<0) a=x;
        return a;
      case "CONCATENATE": {
        StringBuilder b=new StringBuilder();
        for(V x:args) b.append(x.s);
        return t(b.toString());
      }
      default: throw new UnsupportedOperationException(name);
    }
  }
  private void replace(R x,V a,V b,String mode) {
    String s=raw(x);
    if(mode.equals("ALL")) store(x,s.replace(a.s,b.s));
    else {
      int at=mode.equals("FIRST")?s.indexOf(a.s):0;
      if(at<0 || a.s.isEmpty()) return;
      int p=at;
      while(s.startsWith(a.s,p)){
        p+=a.s.length();
        if(mode.equals("FIRST")) break;
      }
      store(x,s.substring(0,at)+b.s.repeat((p-at)/a.s.length())+s.substring(p));
    }
  }
  private void tally(R dest,V val,String mode,V token,V before) {
    String s=val.s;
    if(before!=null) s=prefix(s,s.indexOf(before.s));
    int count=0;
    if(mode.equals("CHARACTERS")) count=s.length();
    else if(!token.s.isEmpty()) {
      for(int p=0;p<s.length();) {
        if(s.startsWith(token.s,p)){count++;p+=token.s.length();}
        else if(mode.equals("LEADING")) break;
        else p++;
      }
    }
    put(n(i(v(dest))+count),dest);
  }
  private void join(R dest,R ptr,V... values) {
    int pos=ptr==null?0:i(v(ptr))-1;
    if(pos<0 || pos>=dest.size) return;
    for(V value:values) {
      int count=Math.min(dest.size-pos,value.s.length());
      value.s.getChars(0,count,memory,dest.off+pos);
      pos+=count;
    }
    if(ptr!=null) put(n(pos+1),ptr);
  }
  private void split(R dest,R ptr,V val,V sep,R delim,R count) {
    int pos=ptr==null?0:i(v(ptr))-1;
    if(pos<0 || pos>=val.s.length()) return;
    int end=val.s.indexOf(sep.s,pos);
    int stop=end<0?val.s.length():end;
    store(dest,val.s.substring(pos,stop));
    if(delim!=null) store(delim,end<0?"":sep.s);
    if(count!=null) put(n(stop-pos),count);
    if(ptr!=null) put(n(stop+1+(end<0?0:sep.s.length())),ptr);
  }
  private void response(int code,R eib,R resp,R resp2) {
    put(n(code),eib);
    if(resp!=null) put(n(code),resp);
    if(resp2!=null) put(n(0),resp2);
  }
  private int read(V file,V key,int len,R dest) {
    byte[] bytes=db.read(file.s.trim(),prefix(key.s,len));
    if(bytes==null) return 13;
    store(dest,new String(bytes,StandardCharsets.ISO_8859_1));
    return 0;
  }
  private int browse(V file,V key,int len) {
    String name=file.s.trim();
    Iterator<byte[]> rows=db.scan(name,prefix(key.s,len)).iterator();
    scans.put(name,rows);
    return rows.hasNext()?0:13;
  }
  private int nextRow(V file,R dest,R key,R view) {
    Iterator<byte[]> rows=scans.get(file.s.trim());
    if(rows==null || !rows.hasNext()) return 20;
    store(dest,new String(rows.next(),StandardCharsets.ISO_8859_1));
    if(key!=null) store(key,raw(view));
    return 0;
  }
  private int endBrowse(V file) { scans.remove(file.s.trim()); return 0; }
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
    boolean changed=false;
    for(F f:map(name)) {
      Port.Field prior=frame==null?null:frame.fields().get(f.name);
      String s=prior==null?f.initial:prior.text();
      if(f.role.equals("key")) { s=input; changed=true; }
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
  private static boolean editable(char attr,boolean fallback) {
    if(attr==0) return fallback;
    if(" AHI<(&JQR".indexOf(attr)>=0) return true;
    if("-/YZ%0189@".indexOf(attr)>=0) return false;
    return (attr&32)==0;
  }
  private int send(V name,boolean cursor,boolean dataOnly) {
    var values=new LinkedHashMap<String,Port.Field>();
    String target="-", initial="-";
    for(F f:map(name)) {
      R out=r(f.base+"O");
      String s=raw(out);
      if(s.chars().allMatch(ch->ch==0)) s=f.initial;
      s=prefix(s.replace('\0',' '),f.size);
      boolean edit=f.edit;
      if(dataOnly && frame!=null && frame.fields().containsKey(f.name))
        edit=frame.fields().get(f.name).editable();
      edit=editable(raw(r(f.base+"A")).charAt(0),edit);
      if(f.ic) initial=f.name;
      if(cursor && i(v(r(f.base+"L")))==-1 && target.equals("-")) target=f.name;
      values.put(f.name,new Port.Field(f.row,f.col,f.size,edit,s));
    }
    frame=new Port.Frame(name.s.trim(),target.equals("-")?initial:target,values);
    sent=true;
    return 0;
  }

private void define0(){
def("u0_WS-PROGRAM",0,8,"X",0,0,"",0,1);
def("u0_WS-FUNCTION",8,3,"X",0,0,"",0,1);
def("u0_WS-SCREEN-ID",11,5,"X",0,0,"",0,1);
def("u0_WS-RESP",16,4,"B",8,0,"",0,1);
def("u0_WS-RESP2",20,4,"B",8,0,"",0,1);
def("u0_WS-GUEST-INPUT",24,408,"G",0,0,"",0,1);
def("u0_GM-ACTION",24,1,"X",0,0,"",0,1);
def("u0_GM-GUESTNO",25,6,"X",0,0,"",0,1);
def("u0_GM-GUEST",31,194,"G",0,0,"",0,1);
def("u0_GM-LAST",31,25,"X",0,0,"",0,1);
def("u0_GM-FIRST",56,20,"X",0,0,"",0,1);
def("u0_GM-ADDR1",76,30,"X",0,0,"",0,1);
def("u0_GM-ADDR2",106,30,"X",0,0,"",0,1);
def("u0_GM-CITY",136,20,"X",0,0,"",0,1);
def("u0_GM-POSTAL",156,10,"X",0,0,"",0,1);
def("u0_GM-COUNTRY",166,2,"X",0,0,"",0,1);
def("u0_GM-PHONE",168,16,"X",0,0,"",0,1);
def("u0_GM-EMAIL",184,40,"X",0,0,"",0,1);
def("u0_GM-LOYALTY",224,1,"X",0,0,"",0,1);
def("u0_GM-OPEN",225,3,"X",0,0,"",0,1);
def("u0_GM-TOTAL",228,3,"X",0,0,"",0,1);
def("u0_GM-MODE",231,1,"X",0,0,"",0,1);
def("u0_GM-SHOWN-GUESTNO",232,6,"D",6,0,"",0,1);
def("u0_GM-READ-GUEST",238,194,"X",0,0,"",0,1);
def("u0_WS-SLOT-GST",432,1,"D",1,0,"",0,1);
def("u0_WS-VALUES",433,42,"G",0,0,"",0,1);
def("u0_WS-BUSINESS-DATE",433,8,"D",8,0,"",0,1);
def("u0_WS-GUEST-NO",441,6,"D",6,0,"",0,1);
def("u0_WS-OPEN-COUNT",447,5,"D",5,0,"",0,1);
def("u0_WS-TOTAL-COUNT",452,5,"D",5,0,"",0,1);
def("u0_WS-COUNT-EDIT",457,3,"E",1,0,"ZZ9",0,1);
def("u0_WS-SEEN-GST-COUNT",460,7,"D",7,0,"",0,1);
def("u0_WS-OLD-COUNT",467,4,"P",7,0,"",0,1);
def("u0_WS-NEW-COUNT",471,4,"P",7,0,"",0,1);
def("u0_WS-SAVED-STATE",475,1,"X",0,0,"",0,1);
def("u0_WS-TEXT-CHECK",476,14,"G",0,0,"",0,1);
def("u0_WS-POS",476,2,"D",2,0,"",0,1);
def("u0_WS-LENGTH",478,2,"D",2,0,"",0,1);
def("u0_WS-AT-POS",480,2,"D",2,0,"",0,1);
def("u0_WS-AT-COUNT",482,2,"D",2,0,"",0,1);
def("u0_WS-DOT-COUNT",484,2,"D",2,0,"",0,1);
def("u0_WS-SPACE-COUNT",486,2,"D",2,0,"",0,1);
def("u0_WS-CHAR",488,1,"X",0,0,"",0,1);
def("u0_WS-TEXT-FLAG",489,1,"X",0,0,"",0,1);
def("u0_WS-NUMBER-CHECK",490,19,"G",0,0,"",0,1);
def("u0_WS-NUM-TEXT",490,7,"X",0,0,"",0,1);
def("u0_WS-NUM-DIGITS",497,2,"D",2,0,"",0,1);
def("u0_WS-NUM-SPACES",499,2,"D",2,0,"",0,1);
def("u0_WS-NUM-VALUE",501,7,"D",7,0,"",0,1);
def("u0_WS-NUM-FLAG",508,1,"X",0,0,"",0,1);
def("u0_WS-FLAGS",509,3,"G",0,0,"",0,1);
def("u0_WS-SEND-MODE",509,1,"X",0,0,"",0,1);
def("u0_WS-ERROR-FIELD",510,1,"X",0,0,"",0,1);
def("u0_WS-RECORD-STATE",511,1,"X",0,0,"",0,1);
def("u0_WS-GUEST-ATTR",512,1,"X",0,0,"",0,1);
def("u0_WS-AUDIT-ACTION",513,1,"X",0,0,"",0,1);
def("u0_WS-DATE-TEXT",514,10,"X",0,0,"",0,1);
def("u0_WS-MESSAGE",524,79,"X",0,0,"",0,1);
def("u0_WS-BROWSE",603,23,"G",0,0,"",0,1);
def("u0_WS-P1-KEY",603,21,"G",0,0,"",0,1);
def("u0_WS-P1-GUEST",603,6,"D",6,0,"",0,1);
def("u0_WS-P1-ARRIVAL",609,8,"D",8,0,"",0,1);
def("u0_WS-P1-NUMBER",617,7,"D",7,0,"",0,1);
def("u0_WS-BROWSE-OPEN",624,1,"X",0,0,"",0,1);
def("u0_WS-BROWSE-END",625,1,"X",0,0,"",0,1);
def("u0_BICTL-REC",626,40,"G",0,0,"",0,1);
def("u0_CTL-KEY",626,1,"D",1,0,"",0,1);
def("u0_CTL-BUS-DATE",627,8,"D",8,0,"",0,1);
def("u0_CTL-NEXT-RESNO",635,7,"D",7,0,"",0,1);
def("u0_CTL-NEXT-GUESTNO",642,6,"D",6,0,"",0,1);
def("u0_CTL-AUDIT-STATE",648,1,"X",0,0,"",0,1);
def("u0_CTL-AUDIT-PHASE",649,1,"D",1,0,"",0,1);
def("u0_CTL-AUDIT-LASTKEY",650,7,"D",7,0,"",0,1);
def("u0_CTL-CHANGE-COUNT",657,4,"P",7,0,"",0,1);
def("u0_BIGST-REC",666,208,"G",0,0,"",0,1);
def("u0_GST-NUMBER",666,6,"D",6,0,"",0,1);
def("u0_GST-LAST",672,25,"X",0,0,"",0,1);
def("u0_GST-FIRST",697,20,"X",0,0,"",0,1);
def("u0_GST-ADDR1",717,30,"X",0,0,"",0,1);
def("u0_GST-ADDR2",747,30,"X",0,0,"",0,1);
def("u0_GST-CITY",777,20,"X",0,0,"",0,1);
def("u0_GST-POSTAL",797,10,"X",0,0,"",0,1);
def("u0_GST-COUNTRY",807,2,"X",0,0,"",0,1);
def("u0_GST-PHONE",809,16,"X",0,0,"",0,1);
def("u0_GST-EMAIL",825,40,"X",0,0,"",0,1);
def("u0_GST-LOYALTY",865,1,"X",0,0,"",0,1);
def("u0_GST-CHANGE-COUNT",866,4,"P",7,0,"",0,1);
def("u0_BIRSV-REC",874,96,"G",0,0,"",0,1);
def("u0_RSV-NUMBER",874,7,"D",7,0,"",0,1);
def("u0_RSV-P3-KEY",881,11,"G",0,0,"",0,1);
def("u0_RSV-TYPE",881,3,"X",0,0,"",0,1);
def("u0_RSV-ARRIVAL",884,8,"D",8,0,"",0,1);
def("u0_RSV-P1-KEY",892,21,"G",0,0,"",0,1);
def("u0_RSV-GUEST",892,6,"D",6,0,"",0,1);
def("u0_RSV-P2-KEY",898,15,"G",0,0,"",0,1);
def("u0_RSV-P2-ARRIVAL",898,8,"D",8,0,"",0,1);
def("u0_RSV-P2-NUMBER",906,7,"D",7,0,"",0,1);
def("u0_RSV-DEPART",913,8,"D",8,0,"",0,1);
def("u0_RSV-GUESTS",921,1,"D",1,0,"",0,1);
def("u0_RSV-STATUS",922,1,"X",0,0,"",0,1);
def("u0_RSV-ROOM",923,3,"D",3,0,"",0,1);
def("u0_RSV-RATE",926,4,"P",7,2,"",0,1);
def("u0_RSV-DISC",930,2,"D",2,0,"",0,1);
def("u0_RSV-DEPOSIT",932,5,"P",9,2,"",0,1);
def("u0_RSV-POSTED-THRU",937,8,"D",8,0,"",0,1);
def("u0_RSV-BOOKED-ON",945,8,"D",8,0,"",0,1);
def("u0_RSV-NEXT-SEQ",953,3,"D",3,0,"",0,1);
def("u0_RSV-INVOICED",956,1,"X",0,0,"",0,1);
def("u0_RSV-CHANGE-COUNT",957,4,"P",7,0,"",0,1);
def("u0_BIVCCOMM",970,1485,"G",0,0,"",0,1);
def("u0_CA-HEADER",970,38,"G",0,0,"",0,1);
def("u0_CA-EYECATCHER",970,4,"X",0,0,"",0,1);
def("u0_CA-PROGRAM",974,8,"X",0,0,"",0,1);
def("u0_CA-FUNCTION",982,3,"X",0,0,"",0,1);
def("u0_CA-SCREEN",985,5,"X",0,0,"",0,1);
def("u0_CA-STATE",990,1,"X",0,0,"",0,1);
def("u0_CA-ACTION",991,1,"X",0,0,"",0,1);
def("u0_CA-BUSINESS-DATE",992,8,"D",8,0,"",0,1);
def("u0_CA-AUDIT-STATE",1000,1,"X",0,0,"",0,1);
def("u0_CA-FILE-HOLD",1001,1,"X",0,0,"",0,1);
def("u0_CA-NEXT-MSG-ID",1002,6,"X",0,0,"",0,1);
def("u0_CA-KEYS",1008,27,"G",0,0,"",0,1);
def("u0_CA-RES-NO",1008,7,"D",7,0,"",0,1);
def("u0_CA-GUEST-NO",1015,6,"D",6,0,"",0,1);
def("u0_CA-ROOM-NO",1021,3,"D",3,0,"",0,1);
def("u0_CA-ROOM-TYPE",1024,3,"X",0,0,"",0,1);
def("u0_CA-CHARGE-CODE",1027,4,"X",0,0,"",0,1);
def("u0_CA-FOLIO-SEQ",1031,3,"D",3,0,"",0,1);
def("u0_CA-FLOOR",1034,1,"D",1,0,"",0,1);
def("u0_CA-COUNTERS",1035,89,"G",0,0,"",0,1);
def("u0_CA-COUNTER-USED",1035,1,"D",1,0,"",0,1);
def("u0_CA-COUNTER",1036,22,"G",0,0,"",22,4);
def("u0_CA-CNT-FILE",1036,8,"X",0,0,"",22,4);
def("u0_CA-CNT-KEY",1044,10,"X",0,0,"",22,4);
def("u0_CA-CNT-VALUE",1054,4,"P",7,0,"",22,4);
def("u0_CA-LINK",1124,113,"G",0,0,"",0,1);
def("u0_CA-RETURN-FUNCTION",1124,3,"X",0,0,"",0,1);
def("u0_CA-RETURN-PAGE",1127,3,"D",3,0,"",0,1);
def("u0_CA-RETURN-INPUT",1130,80,"X",0,0,"",0,1);
def("u0_CA-LINK-TYPE",1210,3,"X",0,0,"",0,1);
def("u0_CA-LINK-ARRIVAL",1213,8,"D",8,0,"",0,1);
def("u0_CA-LINK-DEPARTURE",1221,8,"D",8,0,"",0,1);
def("u0_CA-LINK-GUESTS",1229,1,"D",1,0,"",0,1);
def("u0_CA-LINK-ACTION",1230,1,"X",0,0,"",0,1);
def("u0_CA-LINK-MSG-ID",1231,6,"X",0,0,"",0,1);
def("u0_CA-PAGING",1237,18,"G",0,0,"",0,1);
def("u0_CA-PAGE-NO",1237,3,"D",3,0,"",0,1);
def("u0_CA-PAGE-EDGE",1240,1,"X",0,0,"",0,1);
def("u0_CA-PAGE-PATH",1241,8,"X",0,0,"",0,1);
def("u0_CA-SWEEP-COUNTS",1249,6,"G",0,0,"",0,1);
def("u0_CA-SWEEP-SKIPPED",1249,2,"P",3,0,"",0,1);
def("u0_CA-SWEEP-SERVICE",1251,2,"P",3,0,"",0,1);
def("u0_CA-SWEEP-CLEANED",1253,2,"P",3,0,"",0,1);
def("u0_CA-INPUT",1255,1200,"X",0,0,"",0,1);
def("u0_BIVCAUD",2455,80,"G",0,0,"",0,1);
def("u0_AU-BUSINESS-DATE",2455,8,"D",8,0,"",0,1);
def("u0_AU-TRANSID",2463,4,"X",0,0,"",0,1);
def("u0_AU-FUNCTION",2467,3,"X",0,0,"",0,1);
def("u0_AU-ACTION",2470,1,"X",0,0,"",0,1);
def("u0_AU-FILE",2471,3,"X",0,0,"",0,1);
}
private void define1(){
def("u0_AU-KEY",2474,10,"X",0,0,"",0,1);
def("u0_AU-TERMID",2484,4,"X",0,0,"",0,1);
def("u0_BIVCATTR",2535,34,"G",0,0,"",0,1);
def("u0_AT-INPUT",2535,10,"G",0,0,"",0,1);
def("u0_AT-UNPROT",2535,1,"X",0,0,"",0,1);
def("u0_AT-UNPROT-FSET",2536,1,"X",0,0,"",0,1);
def("u0_AT-UNPROT-BRT",2537,1,"X",0,0,"",0,1);
def("u0_AT-UNPROT-BRT-FSET",2538,1,"X",0,0,"",0,1);
def("u0_AT-UNPROT-DRK",2539,1,"X",0,0,"",0,1);
def("u0_AT-UNPROT-DRK-FSET",2540,1,"X",0,0,"",0,1);
def("u0_AT-NUM",2541,1,"X",0,0,"",0,1);
def("u0_AT-NUM-FSET",2542,1,"X",0,0,"",0,1);
def("u0_AT-NUM-BRT",2543,1,"X",0,0,"",0,1);
def("u0_AT-NUM-BRT-FSET",2544,1,"X",0,0,"",0,1);
def("u0_AT-OUTPUT",2545,10,"G",0,0,"",0,1);
def("u0_AT-PROT",2545,1,"X",0,0,"",0,1);
def("u0_AT-PROT-FSET",2546,1,"X",0,0,"",0,1);
def("u0_AT-PROT-BRT",2547,1,"X",0,0,"",0,1);
def("u0_AT-PROT-BRT-FSET",2548,1,"X",0,0,"",0,1);
def("u0_AT-PROT-DRK",2549,1,"X",0,0,"",0,1);
def("u0_AT-ASKIP",2550,1,"X",0,0,"",0,1);
def("u0_AT-ASKIP-FSET",2551,1,"X",0,0,"",0,1);
def("u0_AT-ASKIP-BRT",2552,1,"X",0,0,"",0,1);
def("u0_AT-ASKIP-BRT-FSET",2553,1,"X",0,0,"",0,1);
def("u0_AT-ASKIP-DRK",2554,1,"X",0,0,"",0,1);
def("u0_AT-COLORS",2555,8,"G",0,0,"",0,1);
def("u0_AT-COLOR-DEFAULT",2555,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-BLUE",2556,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-RED",2557,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-PINK",2558,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-GREEN",2559,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-TURQUOISE",2560,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-YELLOW",2561,1,"X",0,0,"",0,1);
def("u0_AT-COLOR-NEUTRAL",2562,1,"X",0,0,"",0,1);
def("u0_AT-HIGHLIGHTS",2563,4,"G",0,0,"",0,1);
def("u0_AT-HILIGHT-DEFAULT",2563,1,"X",0,0,"",0,1);
def("u0_AT-HILIGHT-BLINK",2564,1,"X",0,0,"",0,1);
def("u0_AT-HILIGHT-REVERSE",2565,1,"X",0,0,"",0,1);
def("u0_AT-HILIGHT-UNDERLINE",2566,1,"X",0,0,"",0,1);
def("u0_AT-CURSOR-LENGTH",2567,2,"B",4,0,"",0,1);
def("u0_BIVCEDIT",2569,225,"G",0,0,"",0,1);
def("u0_ED-INPUT",2569,88,"G",0,0,"",0,1);
def("u0_ED-FUNCTION",2569,1,"X",0,0,"",0,1);
def("u0_ED-SIGN",2570,1,"X",0,0,"",0,1);
def("u0_ED-MSG-ID",2571,6,"X",0,0,"",0,1);
def("u0_ED-VALUES",2577,80,"G",0,0,"",0,1);
def("u0_ED-VALUE",2577,20,"X",0,0,"",20,4);
def("u0_ED-FIELDS",2657,35,"G",0,0,"",0,1);
def("u0_ED-DATE-TEXT",2657,10,"X",0,0,"",0,1);
def("u0_ED-DATE",2667,8,"D",8,0,"",0,1);
def("u0_ED-AMOUNT-TEXT",2675,12,"X",0,0,"",0,1);
def("u0_ED-AMOUNT",2687,5,"P",9,2,"",0,1);
def("u0_ED-OUTPUT",2692,102,"G",0,0,"",0,1);
def("u0_ED-MSG-LINE",2692,100,"X",0,0,"",0,1);
def("u0_ED-RC",2792,2,"D",2,0,"",0,1);
def("u0_BIVCERR",2794,193,"G",0,0,"",0,1);
def("u0_ER-EYECATCHER",2794,4,"X",0,0,"",0,1);
def("u0_ER-KIND",2798,1,"X",0,0,"",0,1);
def("u0_ER-PROGRAM",2799,8,"X",0,0,"",0,1);
def("u0_ER-PARAGRAPH",2807,30,"X",0,0,"",0,1);
def("u0_ER-COMMAND",2837,30,"X",0,0,"",0,1);
def("u0_ER-RESP",2867,8,"S",8,0,"",0,1);
def("u0_ER-RESP2",2875,8,"S",8,0,"",0,1);
def("u0_ER-FILE",2883,8,"X",0,0,"",0,1);
def("u0_ER-RIDFLD",2891,10,"X",0,0,"",0,1);
def("u0_ER-ABCODE",2901,4,"X",0,0,"",0,1);
def("u0_ER-TRANSID",2905,4,"X",0,0,"",0,1);
def("u0_ER-TERMID",2909,4,"X",0,0,"",0,1);
def("u0_ER-FUNCTION",2913,3,"X",0,0,"",0,1);
def("u0_ER-ROLLBACK",2916,1,"X",0,0,"",0,1);
def("u0_ER-DETAIL",2917,70,"X",0,0,"",0,1);
def("u0_DFHCOMMAREA",2987,4096,"X",0,0,"",0,1);
def("u0_EIBCALEN",7083,2,"B",8,0,"",0,1);
def("u0_EIBAID",7085,1,"X",8,0,"",0,1);
def("u0_EIBRESP",7086,4,"B",8,0,"",0,1);
def("u0_EIBRESP2",7090,4,"B",8,0,"",0,1);
def("u0_SQLCODE",7094,4,"B",8,0,"",0,1);
def("u0_RETURN-CODE",7098,4,"B",8,0,"",0,1);
def("u0_BI06AO",7102,376,"G",0,0,"",0,1);
def("u0_HDDATEL",7102,2,"B",4,0,"",0,1);
def("u0_HDDATEA",7104,1,"X",0,0,"",0,1);
def("u0_HDDATEC",7105,1,"X",0,0,"",0,1);
def("u0_HDDATEH",7106,1,"X",0,0,"",0,1);
def("u0_HDDATEO",7107,10,"X",0,0,"",0,1);
def("u0_ACTIONL",7117,2,"B",4,0,"",0,1);
def("u0_ACTIONA",7119,1,"X",0,0,"",0,1);
def("u0_ACTIONC",7120,1,"X",0,0,"",0,1);
def("u0_ACTIONH",7121,1,"X",0,0,"",0,1);
def("u0_ACTIONO",7122,1,"X",0,0,"",0,1);
def("u0_GUESTNOL",7123,2,"B",4,0,"",0,1);
def("u0_GUESTNOA",7125,1,"X",0,0,"",0,1);
def("u0_GUESTNOC",7126,1,"X",0,0,"",0,1);
def("u0_GUESTNOH",7127,1,"X",0,0,"",0,1);
def("u0_GUESTNOO",7128,6,"X",0,0,"",0,1);
def("u0_GLASTL",7134,2,"B",4,0,"",0,1);
def("u0_GLASTA",7136,1,"X",0,0,"",0,1);
def("u0_GLASTC",7137,1,"X",0,0,"",0,1);
def("u0_GLASTH",7138,1,"X",0,0,"",0,1);
def("u0_GLASTO",7139,25,"X",0,0,"",0,1);
def("u0_GFIRSTL",7164,2,"B",4,0,"",0,1);
def("u0_GFIRSTA",7166,1,"X",0,0,"",0,1);
def("u0_GFIRSTC",7167,1,"X",0,0,"",0,1);
def("u0_GFIRSTH",7168,1,"X",0,0,"",0,1);
def("u0_GFIRSTO",7169,20,"X",0,0,"",0,1);
def("u0_ADDR1L",7189,2,"B",4,0,"",0,1);
def("u0_ADDR1A",7191,1,"X",0,0,"",0,1);
def("u0_ADDR1C",7192,1,"X",0,0,"",0,1);
def("u0_ADDR1H",7193,1,"X",0,0,"",0,1);
def("u0_ADDR1O",7194,30,"X",0,0,"",0,1);
def("u0_ADDR2L",7224,2,"B",4,0,"",0,1);
def("u0_ADDR2A",7226,1,"X",0,0,"",0,1);
def("u0_ADDR2C",7227,1,"X",0,0,"",0,1);
def("u0_ADDR2H",7228,1,"X",0,0,"",0,1);
def("u0_ADDR2O",7229,30,"X",0,0,"",0,1);
def("u0_CITYL",7259,2,"B",4,0,"",0,1);
def("u0_CITYA",7261,1,"X",0,0,"",0,1);
def("u0_CITYC",7262,1,"X",0,0,"",0,1);
def("u0_CITYH",7263,1,"X",0,0,"",0,1);
def("u0_CITYO",7264,20,"X",0,0,"",0,1);
def("u0_POSTALL",7284,2,"B",4,0,"",0,1);
def("u0_POSTALA",7286,1,"X",0,0,"",0,1);
def("u0_POSTALC",7287,1,"X",0,0,"",0,1);
def("u0_POSTALH",7288,1,"X",0,0,"",0,1);
def("u0_POSTALO",7289,10,"X",0,0,"",0,1);
def("u0_COUNTRYL",7299,2,"B",4,0,"",0,1);
def("u0_COUNTRYA",7301,1,"X",0,0,"",0,1);
def("u0_COUNTRYC",7302,1,"X",0,0,"",0,1);
def("u0_COUNTRYH",7303,1,"X",0,0,"",0,1);
def("u0_COUNTRYO",7304,2,"X",0,0,"",0,1);
def("u0_PHONEL",7306,2,"B",4,0,"",0,1);
def("u0_PHONEA",7308,1,"X",0,0,"",0,1);
def("u0_PHONEC",7309,1,"X",0,0,"",0,1);
def("u0_PHONEH",7310,1,"X",0,0,"",0,1);
def("u0_PHONEO",7311,16,"X",0,0,"",0,1);
def("u0_EMAILL",7327,2,"B",4,0,"",0,1);
def("u0_EMAILA",7329,1,"X",0,0,"",0,1);
def("u0_EMAILC",7330,1,"X",0,0,"",0,1);
def("u0_EMAILH",7331,1,"X",0,0,"",0,1);
def("u0_EMAILO",7332,40,"X",0,0,"",0,1);
def("u0_LOYALTYL",7372,2,"B",4,0,"",0,1);
def("u0_LOYALTYA",7374,1,"X",0,0,"",0,1);
def("u0_LOYALTYC",7375,1,"X",0,0,"",0,1);
def("u0_LOYALTYH",7376,1,"X",0,0,"",0,1);
def("u0_LOYALTYO",7377,1,"X",0,0,"",0,1);
def("u0_OPENBKL",7378,2,"B",4,0,"",0,1);
def("u0_OPENBKA",7380,1,"X",0,0,"",0,1);
def("u0_OPENBKC",7381,1,"X",0,0,"",0,1);
def("u0_OPENBKH",7382,1,"X",0,0,"",0,1);
def("u0_OPENBKO",7383,3,"X",0,0,"",0,1);
def("u0_TOTALBKL",7386,2,"B",4,0,"",0,1);
def("u0_TOTALBKA",7388,1,"X",0,0,"",0,1);
def("u0_TOTALBKC",7389,1,"X",0,0,"",0,1);
def("u0_TOTALBKH",7390,1,"X",0,0,"",0,1);
def("u0_TOTALBKO",7391,3,"X",0,0,"",0,1);
def("u0_MSGLINEL",7394,2,"B",4,0,"",0,1);
def("u0_MSGLINEA",7396,1,"X",0,0,"",0,1);
def("u0_MSGLINEC",7397,1,"X",0,0,"",0,1);
def("u0_MSGLINEH",7398,1,"X",0,0,"",0,1);
def("u0_MSGLINEO",7399,79,"X",0,0,"",0,1);
def("u1_WS-MESSAGE-IDS",7478,18,"G",0,0,"",0,1);
}
private void define2(){
def("u1_WS-MSG-BAD-DATE",7478,6,"X",0,0,"",0,1);
def("u1_WS-MSG-BAD-AMOUNT",7484,6,"X",0,0,"",0,1);
def("u1_WS-MSG-EMPTY",7490,6,"X",0,0,"",0,1);
def("u1_WS-SCREEN-DATE",7496,10,"G",0,0,"",0,1);
def("u1_WS-SD-YEAR",7496,4,"X",0,0,"",0,1);
def("u1_WS-SD-DASH-1",7500,1,"X",0,0,"",0,1);
def("u1_WS-SD-MONTH",7501,2,"X",0,0,"",0,1);
def("u1_WS-SD-DASH-2",7503,1,"X",0,0,"",0,1);
def("u1_WS-SD-DAY",7504,2,"X",0,0,"",0,1);
def("u1_WS-DATE-DIGITS",7506,8,"X",0,0,"",0,1);
def("u1_WS-DATE-NUMBER",7514,8,"D",8,0,"",0,1);
def("u1_WS-STORED-DATE",7522,8,"G",0,0,"",0,1);
def("u1_WS-ST-YEAR",7522,4,"D",4,0,"",0,1);
def("u1_WS-ST-MONTH",7526,2,"D",2,0,"",0,1);
def("u1_WS-ST-DAY",7528,2,"D",2,0,"",0,1);
def("u1_WS-AMOUNT-SCAN",7530,16,"G",0,0,"",0,1);
def("u1_WS-LEADING",7530,2,"B",3,0,"",0,1);
def("u1_WS-TRAILING",7532,2,"B",3,0,"",0,1);
def("u1_WS-SCAN-POS",7534,2,"B",3,0,"",0,1);
def("u1_WS-SCAN-END",7536,2,"B",3,0,"",0,1);
def("u1_WS-WHOLE-DIGITS",7538,2,"B",3,0,"",0,1);
def("u1_WS-CENT-DIGITS",7540,2,"B",3,0,"",0,1);
def("u1_WS-POINTS",7542,2,"B",3,0,"",0,1);
def("u1_WS-SCAN-CHAR",7544,1,"X",0,0,"",0,1);
def("u1_WS-AMOUNT-FLAG",7545,1,"X",0,0,"",0,1);
def("u1_WS-AMOUNT-EDITED",7546,11,"E",3,2,"-------9.99",0,1);
def("u1_WS-MESSAGE-WORK",7557,273,"G",0,0,"",0,1);
def("u1_WS-MSG-ID",7557,6,"X",0,0,"",0,1);
def("u1_WS-MSG-TEXT",7563,84,"X",0,0,"",0,1);
def("u1_WS-MSG-FLAG",7647,1,"X",0,0,"",0,1);
def("u1_WS-TEXT-LEN",7648,2,"B",3,0,"",0,1);
def("u1_WS-TEXT-PTR",7650,2,"B",3,0,"",0,1);
def("u1_WS-LINE-PTR",7652,2,"B",3,0,"",0,1);
def("u1_WS-PIECE",7654,84,"X",0,0,"",0,1);
def("u1_WS-PIECE-LEN",7738,2,"B",3,0,"",0,1);
def("u1_WS-PIECE-END",7740,2,"X",0,0,"",0,1);
def("u1_WS-NAME",7742,84,"X",0,0,"",0,1);
def("u1_WS-VALUE-NO",7826,2,"B",3,0,"",0,1);
def("u1_WS-VALUE-LEN",7828,2,"B",3,0,"",0,1);
def("u1_WS-VALUE-COUNT",7830,2,"B",3,0,"",0,1);
def("u1_BIVCMSGS",7832,10980,"G",0,0,"",0,1);
def("u1_BIVCMSGS-R",7832,10980,"G",0,0,"",0,1);
def("u1_BIVCMSGS-E",7832,90,"G",0,0,"",90,122);
def("u1_BIVCMSGS-ID",7832,6,"X",0,0,"",90,122);
def("u1_BIVCMSGS-TEXT",7838,84,"X",0,0,"",90,122);
def("u1_BIVCEDIT",18812,225,"G",0,0,"",0,1);
def("u1_ED-INPUT",18812,88,"G",0,0,"",0,1);
def("u1_ED-FUNCTION",18812,1,"X",0,0,"",0,1);
def("u1_ED-SIGN",18813,1,"X",0,0,"",0,1);
def("u1_ED-MSG-ID",18814,6,"X",0,0,"",0,1);
def("u1_ED-VALUES",18820,80,"G",0,0,"",0,1);
def("u1_ED-VALUE",18820,20,"X",0,0,"",20,4);
def("u1_ED-FIELDS",18900,35,"G",0,0,"",0,1);
def("u1_ED-DATE-TEXT",18900,10,"X",0,0,"",0,1);
def("u1_ED-DATE",18910,8,"D",8,0,"",0,1);
def("u1_ED-AMOUNT-TEXT",18918,12,"X",0,0,"",0,1);
def("u1_ED-AMOUNT",18930,5,"P",9,2,"",0,1);
def("u1_ED-OUTPUT",18935,102,"G",0,0,"",0,1);
def("u1_ED-MSG-LINE",18935,100,"X",0,0,"",0,1);
def("u1_ED-RC",19035,2,"D",2,0,"",0,1);
def("u1_BIVCMSGS-X",19037,4,"B",9,0,"",0,1);
def("u1_EIBCALEN",19041,2,"B",8,0,"",0,1);
def("u1_EIBAID",19043,1,"X",8,0,"",0,1);
def("u1_EIBRESP",19044,4,"B",8,0,"",0,1);
def("u1_EIBRESP2",19048,4,"B",8,0,"",0,1);
def("u1_SQLCODE",19052,4,"B",8,0,"",0,1);
def("u1_RETURN-CODE",19056,4,"B",8,0,"",0,1);
field("BI06A","HDDATE",1,70,10,false,false,"","u0_HDDATE","","I");
field("BI06A","ACTION",4,20,1,true,true,"","u0_ACTION","action","I");
field("BI06A","GUESTNO",5,20,6,true,false,"","u0_GUESTNO","key","I");
field("BI06A","GLAST",7,20,25,true,false,"","u0_GLAST","","I");
field("BI06A","GFIRST",8,20,20,true,false,"","u0_GFIRST","","I");
field("BI06A","ADDR1",9,20,30,true,false,"","u0_ADDR1","","I");
field("BI06A","ADDR2",10,20,30,true,false,"","u0_ADDR2","","I");
field("BI06A","CITY",11,20,20,true,false,"","u0_CITY","","I");
field("BI06A","POSTAL",11,63,10,true,false,"","u0_POSTAL","","I");
field("BI06A","COUNTRY",12,20,2,true,false,"","u0_COUNTRY","","I");
field("BI06A","PHONE",13,20,16,true,false,"","u0_PHONE","","I");
field("BI06A","EMAIL",14,20,40,true,false,"","u0_EMAIL","","I");
field("BI06A","LOYALTY",15,20,1,true,false,"","u0_LOYALTY","","I");
field("BI06A","OPENBK",17,20,3,false,false,"","u0_OPENBK","","I");
field("BI06A","TOTALBK",17,58,3,false,false,"","u0_TOTALBK","","I");
field("BI06A","MSGLINE",23,1,79,false,false,"","u0_MSGLINE","","I");
}
public Candidate(){
defaults=new char[19060];
"                \000\000\000\000\000\000\000\000                                                                                                                                                                                                                000000                                                                                                                                                                                                  0000000000000000000000000   0000000\000\000\000\014\000\000\000\014 000000000000         00000000000                                                                                               000000000000000000000  0000000000000000000000 00000000\000\000\000\014     000000                                                                                                                                                                                                  \000\000\000\014    0000000   00000000000000000000000000000000000000 000\000\000\000\01400\000\000\000\000\0140000000000000000000 \000\000\000\014                               00000000        0000000000000000       00000                  \000\000\000\014                  \000\000\000\014                  \000\000\000\014                  \000\000\000\014   000                                                                                   00000000000000000       000         \000\014\000\014\000\014                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                00000000                                                                                                        \000\000                                                                                                  00000000            \000\000\000\000\014                                                                                                    00                                                                         0000000000000000                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        \000\000 \000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000             \000\000    \000\000         \000\000                            \000\000                       \000\000                                 \000\000                                 \000\000                       \000\000             \000\000     \000\000                   \000\000                                           \000\000    \000\000      \000\000      \000\000                                                                                                                      0000000000000000\000\000\000\000\000\000\000\000\000\000\000\000\000\000                                                                                                        \000\000\000\000\000\000                                                                                    \000\000                                                                                      \000\000\000\000\000\000                                                                                                                                                                        ".getChars(0,8000,defaults,0);
"                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                ".getChars(0,8000,defaults,8000);
"                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              00000000            \000\000\000\000\014                                                                                                    00\000\000\000\000\000\000 \000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000".getChars(0,3060,defaults,16000);
startup=new char[19060];
"BIVO06  F06BI06A\000\000\000\000\000\000\000\000                                                                                                                                                                                                                000000                                                                                                                                                                                                  1000000000000000000000000   0000000\000\000\000\014\000\000\000\014 000000000000         00000000000                                                                                               000000000000000000000NN0000000000000000000000 00000000\000\000\000\014     000000                                                                                                                                                                                                  \000\000\000\014    0000000   00000000000000000000000000000000000000 000\000\000\000\01400\000\000\000\000\0140000000000000000000 \000\000\000\014                               00000000        0000000000000000       00000                  \000\000\000\014                  \000\000\000\014                  \000\000\000\014                  \000\000\000\014   000                                                                                   00000000000000000       000         \000\014\000\014\000\014                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                00000000                                                                         AHI<(&JQR-/YZ%0189@\0001234567\000124\377\377                                                                                                  00000000            \000\000\000\000\014                                                                                                    00BIVE                                                                     0000000000000000                                 N                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      \000\000 \000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000BI006EBI008EBI009E                  0000000000000000\000\000\000\000\000\000\000\000\000\000\000\000\000\000                                                                                                        \000\000\000\000\000\000                                                                                    \000\000                                                                                      \000\000\000\000\000\004BI001ESelection must be a number from 1 to 8.                                             BI002EThat key does nothing on this screen.                                   ".getChars(0,8000,startup,0);
"            BI003ISession ended. Thank you for using Big Iron Inn.                                    BI004EThe night audit is running; updates are on hold until it ends.                      BI005EAnother user changed this data meanwhile. Review it and try again.                  BI006EEnter a valid calendar date as YYYY-MM-DD.                                          BI007INothing was changed.                                                                BI008EEnter an amount with up to 7 digits and 2 decimals, without commas.                 BI009EThis field must not be empty.                                                       BI010EThe record no longer exists; another user removed it.                               BI011EReservation number not found.                                                       BI012EGuest number not found.                                                             BI013ERoom type not found.                                                                BI014WThis is the first page.                                                             BI015WThis is the last page.                                                              BI016EAction must be A, C, D or I.                                                        BI017IEntries checked. Press F10 to save them or F12 to change them.                      BI018WPress F10 to delete this record or F12 to keep it.                                  BI019ENothing is waiting for confirmation; press Enter first.                             BI020EThe arrival date cannot be before the business date.                                BI021EThe departure date must be later than the arrival date.                             BI022EA stay may last from 1 to 14 nights.                                                BI023EThe arrival date may be at most 365 days after the business date.                   BI024EEnter the number of guests as a digit from 1 to 9.                                  BI025EEnter a number in this field.                                                       BI101IFree rooms for {{nights}} nights shown. Mark a type with S and press F6 to book.    BI102WNo room type has a free room on every night of these dates.                         BI103EMark exactly one room type with S before pressing F6.                               BI104EOnly S is allowed in the selection column.                                          BI105EThe selected room type has no free room for these dates.                            BI106IEnter the guest number and any deposit, then press Enter.                           BI201EAction must be N, C, X or I.                                                        BI205ERoom type {{type}} takes at most {{max}} guests.                                    BI206ENo room of this type is free on every night of the stay.                            BI207IBooking checked. Press F10 to confirm it or F12 to change the entries.              BI208IReservation {{res-no}} is booked; estimated stay total {{amount}}.                  BI209EOnly booked reservations change or cancel; this one is {{status}}.                  BI210IChange checked. Press F10 to save it or F12 to change the entries.                  BI211IReservation {{res-no}} is changed.                                                  BI212ICanceling is free of charge. Press F10 to cancel the reservation.                   BI213WA late fee of {{amount}} applies. Press F10 to cancel anyway.                       BI214IReservation {{res-no}} is canceled; the folio balance is {{amount}}.                BI215EThe deposit cannot exceed the estimated stay total of {{amount}}.                   BI216IReservation shown.                                                                  BI217IChange the room type, dates or guests, then press Enter.                            BI218ENothing was changed; change a field or press F12.                                   BI301EEnter a guest number or an arrival date, but not both.                              BI302EStatus filter must be blank, B, I, O, C or N.                                       BI303WNo reservation matches the selection.                                               BI304IPage {{page}} shown. Enter S beside a line to see the reservation.                  BI305EMark only one line with S.                                                          BI306EOnly S is allowed in the selection column.                                          BI401EOnly a booked reservation can be checked in; this one is {{status}}.                BI402ECheck-in is possible only on the arrival date, {{date}}.                            BI403ERoom {{room}} does not exist.                                                       BI404ERoom {{room}} is not of room type {{type}}.                                         BI405ERoom {{room}} is out of service.                                                    BI406ERoom {{room}} is occupied.                                                          BI407ERoom {{room}} has not been cleaned yet.                                             BI408WNo clean free room of this type yet; try again after housekeeping.                  BI409ICheck the reservation and room, then press F10 to check in.                         BI410IThe guest is checked in to room {{room}}.                                           BI501ELines can be posted only while the guest is checked in.                             BI502ECharge code not found.                                                              BI503ECharge code {{code}} is posted by the system only.                                  BI504EThe amount must be from 0.01 to 9999.99.                                            BI505ILine {{seq}} is posted; the balance is now {{amount}}.                              BI506IAdds {{nights}} nights; due {{amount}}. Enter the payment and press F10.            BI507EPayment method must be CA for cash or CC for card.                                  BI508EThe payment must equal the balance due of {{amount}}.                               BI509IThe guest left room {{room}}; the folio is closed with a zero balance.              BI510IFolio shown; the balance is {{amount}}.                                             BI511IPosting checked. Press F10 to post it or F12 to change it.                          BI512EOnly a checked-in guest can be checked out.                                         BI603EThe last name must start with a letter.                                             BI604ECountry must be a two-letter code such as US or NL.                                 BI605EPhone may hold only digits, spaces and the characters + - ( ).                      BI606EEmail must look like name@domain.tld, without spaces.                               BI607ELoyalty level must be N, S or G.                                                    BI609IGuest {{guest-no}} is added.                                                        BI610IGuest {{guest-no}} is changed.                                                      BI612IGuest {{guest-no}} is deleted.                                                      BI613EThe guest has open reservations and cannot be deleted.                              BI614EThe guest has stay history and cannot be deleted.                                   BI615IGuest shown.                                                                        BI702ERoom number needs 3 digits: floor 1 to 9, then room 01 to 99.                       BI703ERoom {{room}} already exists.                                                       BI704ERoom not found.                                                                     BI705EStatus must be S for in service or O for out of service.                            BI706EHousekeeping state must be C for clean or D for dirty.                              BI707ERoom {{room}} is occupied; no service change, retype or delete".getChars(0,8000,startup,8000);
" now.                 BI708EThis change would overbook room type {{type}} on {{date}}.                          BI709ERoom {{room}} appears in reservations and cannot be deleted.                        BI710ERoom type code must be three letters from A to Z.                                   BI711ERoom type {{type}} already exists.                                                  BI712EBeds must be from 1 to 4, and maximum occupancy from the beds up to 6.              BI713ENightly rate must be from 1.00 to 9999.99.                                          BI714ERoom type {{type}} has rooms or reservations; it cannot be deleted.                 BI715IRoom {{room}} is added.                                                             BI716IRoom {{room}} is changed.                                                           BI717IRoom {{room}} is deleted.                                                           BI718IRoom type {{type}} is added.                                                        BI719IRoom type {{type}} is changed; a new rate applies to later bookings.                BI720IRoom type {{type}} is deleted.                                                      BI723EA booked reservation of this type has more guests than the new maximum.             BI801EScope must be A for all floors or a floor digit from 1 to 9.                        BI802EFloor {{floor}} has no rooms.                                                       BI803ISweep running: floor {{floor}} done, {{done}} of {{floors}} floors.                 BI804ISweep done: {{rooms}} rooms, {{cleaned}} cleaned, {{service}} set for service.      BI901ILoaded {{count}} records into {{file}}.                                             BI902ERecord {{number}} of {{file}} rejected: {{reason}}.                                 BI903SThe application store is not empty; the load is stopped.                            BI904INight audit started for business date {{date}}.                                     BI905INight audit resumed in phase {{phase}} after reservation {{res-no}}.                BI907INight audit finished; the business date is now {{date}}.                            BI908SStopped after {{count}} commits as requested by STOPAFTER.                          BI909EInvalid parameter: {{text}}.                                                        BI910IInvoices printed: {{count}}.                                                        BI911EReservation {{res-no}} is not checked out; no invoice is printed.                   BI912IUnloaded {{count}} records from {{file}}.                                           BI913EThe period must start on or after the business date and end on or after its start.  BI914IControl totals: folio net {{amount}}, folio tax {{amount}}, deposits {{amount}}.                                                                                                      00000000            \000\000\000\000\014                                                                                                    00\000\000\000\000\000\000 \000\000\000\000\000\000\000\000\000\000\000\000\000\000\000\000".getChars(0,3060,startup,16000);
define0();
define1();
define2();
}
private void u0_p0_GUEST_MAIN(){
tick();

if ((cmp(v(r("u0_EIBCALEN")),n(r("u0_BIVCCOMM").size))==0)) {
put(v(r("u0_DFHCOMMAREA").cut(i(num("1")),i(n(r("u0_BIVCCOMM").size)))),r("u0_BIVCCOMM"));
} else {
init(r("u0_BIVCCOMM"));
}
u0_p4_READ_CONTROL();
put(fig(" "),r("u0_WS-ERROR-FIELD"));
put(fig(" "),r("u0_WS-MESSAGE"));
if ((cmp(v(r("u0_EIBCALEN")),num("0"))==0) || !((eq(v(r("u0_CA-EYECATCHER")),t("BIVC")))) || !(cmp(v(r("u0_CA-PROGRAM")),v(r("u0_WS-PROGRAM")))==0)) {
u0_p2_START_GUEST();
} else {
put(v(r("u0_CA-INPUT").cut(i(num("1")),i(n(r("u0_WS-GUEST-INPUT").size)))),r("u0_WS-GUEST-INPUT"));
u0_p3_SET_CONTEXT();
if ((eq(v(r("u0_CA-STATE")),t("C"))) || (eq(v(r("u0_CA-STATE")),t("D")))) {
if ((eq(v(r("u0_EIBAID")),t("\363")))) {
u0_p5_RETURN_TO_MENU();
} else if ((eq(v(r("u0_EIBAID")),t("z")))) {
u0_p27_CONFIRM_UPDATE();
} else if ((eq(v(r("u0_EIBAID")),t("|")))) {
u0_p7_LEAVE_CONFIRM();
} else if (truth(true)) {
u0_p9_REJECT_KEY();
}
} else {
if ((eq(v(r("u0_EIBAID")),t("}")))) {
u0_p13_CHECK_ENTRIES();
} else if ((eq(v(r("u0_EIBAID")),t("\363")))) {
u0_p5_RETURN_TO_MENU();
} else if ((eq(v(r("u0_EIBAID")),t("z")))) {
u0_p8_NOTHING_TO_CONFIRM();
} else if ((eq(v(r("u0_EIBAID")),t("|")))) {
u0_p6_CLEAR_SCREEN();
} else if (truth(true)) {
u0_p9_REJECT_KEY();
}
}
}
u0_p1_END_TASK();
}
private void u0_p1_END_TASK(){
tick();
finish(v(r("u0_BIVCCOMM")),i(n(r("u0_BIVCCOMM").size)));
put(t("END-TASK"),r("u0_ER-PARAGRAPH"));
put(t("RETURN TRANSID BV06"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
private void u0_p2_START_GUEST(){
tick();
if ((cmp(v(r("u0_EIBCALEN")),num("0"))==0) || !((eq(v(r("u0_CA-EYECATCHER")),t("BIVC"))))) {
init(r("u0_BIVCCOMM"));
put(t("BIVC"),r("u0_CA-EYECATCHER"));
}
u0_p3_SET_CONTEXT();
u0_p6_CLEAR_SCREEN();
}
private void u0_p3_SET_CONTEXT(){
tick();
put(v(r("u0_WS-PROGRAM")),r("u0_CA-PROGRAM"));
put(v(r("u0_WS-FUNCTION")),r("u0_CA-FUNCTION"));
put(v(r("u0_WS-SCREEN-ID")),r("u0_CA-SCREEN"));
put(v(r("u0_WS-BUSINESS-DATE")),r("u0_CA-BUSINESS-DATE"));
put(v(r("u0_CTL-AUDIT-STATE")),r("u0_CA-AUDIT-STATE"));
}
private void u0_p4_READ_CONTROL(){
tick();
put(num("1"),r("u0_CTL-KEY"));
response(read(t("BICTL"),v(r("u0_CTL-KEY")),-1,r("u0_BICTL-REC")),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if (!(cmp(v(r("u0_WS-RESP")),n(0))==0)) {
put(t("READ-CONTROL"),r("u0_ER-PARAGRAPH"));
put(t("READ BICTL"),r("u0_ER-COMMAND"));
put(t("BICTL"),r("u0_ER-FILE"));
put(v(r("u0_CTL-KEY")),r("u0_ER-RIDFLD"));
u0_p51_FILE_FAILURE();
}
put(v(r("u0_CTL-BUS-DATE")),r("u0_ED-DATE"));
put(t("F"),r("u0_ED-FUNCTION"));
u0_p49_CALL_EDIT_SERVICES();
if (!((eq(v(r("u0_ED-RC")),num("0")))) || (cmp(v(r("u0_CTL-BUS-DATE")),fig("0"))==0)) {
put(t("READ-CONTROL"),r("u0_ER-PARAGRAPH"));
put(t("READ BICTL"),r("u0_ER-COMMAND"));
put(t("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE"),r("u0_ER-DETAIL"));
u0_p52_LEAVE_FOR_ERROR_HANDLER();
}
put(v(r("u0_ED-DATE-TEXT")),r("u0_WS-DATE-TEXT"));
put(v(r("u0_CTL-BUS-DATE")),r("u0_WS-BUSINESS-DATE"));
}
private void u0_p5_RETURN_TO_MENU(){
tick();
put(fig(" "),r("u0_CA-INPUT"),r("u0_CA-NEXT-MSG-ID"));
put(t("E"),r("u0_CA-STATE"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl RETURN-TO-MENU EXEC CICS XCTL");
put(t("RETURN-TO-MENU"),r("u0_ER-PARAGRAPH"));
put(t("XCTL BIVO00"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
private void u0_p6_CLEAR_SCREEN(){
tick();
init(r("u0_WS-GUEST-INPUT"));
put(fig(" "),r("u0_GM-MODE"));
put(t("E"),r("u0_CA-STATE"));
put(fig("0"),r("u0_CA-GUEST-NO"));
init(r("u0_CA-COUNTERS"));
put(t("E"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p7_LEAVE_CONFIRM(){
tick();
put(t("E"),r("u0_CA-STATE"));
put(t("D"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p8_NOTHING_TO_CONFIRM(){
tick();
u0_p10_RECEIVE_SCREEN();
put(t("BI019E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("D"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p9_REJECT_KEY(){
tick();
put(t("BI002E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("E"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p10_RECEIVE_SCREEN(){
tick();
response(receive(t("BI06A")),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if ((eq(v(r("u0_WS-RESP")),n(0)))) {
put(v(r("u0_ACTIONO")),r("u0_GM-ACTION"));
put(v(r("u0_GUESTNOO")),r("u0_GM-GUESTNO"));
put(v(r("u0_GLASTO")),r("u0_GM-LAST"));
put(v(r("u0_GFIRSTO")),r("u0_GM-FIRST"));
put(v(r("u0_ADDR1O")),r("u0_GM-ADDR1"));
put(v(r("u0_ADDR2O")),r("u0_GM-ADDR2"));
put(v(r("u0_CITYO")),r("u0_GM-CITY"));
put(v(r("u0_POSTALO")),r("u0_GM-POSTAL"));
put(v(r("u0_COUNTRYO")),r("u0_GM-COUNTRY"));
put(v(r("u0_PHONEO")),r("u0_GM-PHONE"));
put(v(r("u0_EMAILO")),r("u0_GM-EMAIL"));
put(v(r("u0_LOYALTYO")),r("u0_GM-LOYALTY"));
} else if ((eq(v(r("u0_WS-RESP")),n(36)))) {
put(fig(" "),r("u0_GM-ACTION"),r("u0_GM-GUESTNO"),r("u0_GM-GUEST"));
} else if (truth(true)) {
put(t("RECEIVE-SCREEN"),r("u0_ER-PARAGRAPH"));
put(t("RECEIVE MAP BI06A"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
replace(r("u0_GM-ACTION"),t("_"),fig(" "),"ALL");
replace(r("u0_GM-ACTION"),fig("\000"),fig(" "),"ALL");
replace(r("u0_GM-GUESTNO"),t("_"),fig(" "),"ALL");
replace(r("u0_GM-GUESTNO"),fig("\000"),fig(" "),"ALL");
replace(r("u0_GM-GUEST"),t("_"),fig(" "),"ALL");
replace(r("u0_GM-GUEST"),fig("\000"),fig(" "),"ALL");
put(fn("UPPER-CASE",v(r("u0_GM-ACTION"))),r("u0_GM-ACTION"));
put(fn("UPPER-CASE",v(r("u0_GM-POSTAL"))),r("u0_GM-POSTAL"));
put(fn("UPPER-CASE",v(r("u0_GM-COUNTRY"))),r("u0_GM-COUNTRY"));
put(fn("UPPER-CASE",v(r("u0_GM-PHONE"))),r("u0_GM-PHONE"));
put(fn("UPPER-CASE",v(r("u0_GM-LOYALTY"))),r("u0_GM-LOYALTY"));
put(fn("TRIM-LEADING",v(r("u0_GM-LAST"))),r("u0_GM-LAST"));
put(fn("TRIM-LEADING",v(r("u0_GM-FIRST"))),r("u0_GM-FIRST"));
put(fn("TRIM-LEADING",v(r("u0_GM-ADDR1"))),r("u0_GM-ADDR1"));
put(fn("TRIM-LEADING",v(r("u0_GM-ADDR2"))),r("u0_GM-ADDR2"));
put(fn("TRIM-LEADING",v(r("u0_GM-CITY"))),r("u0_GM-CITY"));
put(fn("TRIM-LEADING",v(r("u0_GM-POSTAL"))),r("u0_GM-POSTAL"));
put(fn("TRIM-LEADING",v(r("u0_GM-COUNTRY"))),r("u0_GM-COUNTRY"));
put(fn("TRIM-LEADING",v(r("u0_GM-PHONE"))),r("u0_GM-PHONE"));
put(fn("TRIM-LEADING",v(r("u0_GM-EMAIL"))),r("u0_GM-EMAIL"));
}
private void u0_p11_SEND_SCREEN(){
tick();
put(fig("\000"),r("u0_BI06AO"));
put(v(r("u0_WS-DATE-TEXT")),r("u0_HDDATEO"));
put(v(r("u0_GM-ACTION")),r("u0_ACTIONO"));
put(v(r("u0_GM-GUESTNO")),r("u0_GUESTNOO"));
put(v(r("u0_GM-LAST")),r("u0_GLASTO"));
put(v(r("u0_GM-FIRST")),r("u0_GFIRSTO"));
put(v(r("u0_GM-ADDR1")),r("u0_ADDR1O"));
put(v(r("u0_GM-ADDR2")),r("u0_ADDR2O"));
put(v(r("u0_GM-CITY")),r("u0_CITYO"));
put(v(r("u0_GM-POSTAL")),r("u0_POSTALO"));
put(v(r("u0_GM-COUNTRY")),r("u0_COUNTRYO"));
put(v(r("u0_GM-PHONE")),r("u0_PHONEO"));
put(v(r("u0_GM-EMAIL")),r("u0_EMAILO"));
put(v(r("u0_GM-LOYALTY")),r("u0_LOYALTYO"));
put(v(r("u0_GM-OPEN")),r("u0_OPENBKO"));
put(v(r("u0_GM-TOTAL")),r("u0_TOTALBKO"));
u0_p12_SET_ATTRIBUTES();
put(v(r("u0_WS-MESSAGE")),r("u0_MSGLINEO"));
put(v(r("u0_WS-GUEST-INPUT")),r("u0_CA-INPUT").cut(i(num("1")),i(n(r("u0_WS-GUEST-INPUT").size))));
if ((eq(v(r("u0_WS-SEND-MODE")),t("E")))) {
response(send(t("BI06A"),true,false),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
} else {
response(send(t("BI06A"),true,true),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
}
if (!(cmp(v(r("u0_WS-RESP")),n(0))==0)) {
put(t("SEND-SCREEN"),r("u0_ER-PARAGRAPH"));
put(t("SEND MAP BI06A"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
}
private void u0_p12_SET_ATTRIBUTES(){
tick();
if ((((eq(v(r("u0_CA-STATE")),t("C"))) || (eq(v(r("u0_CA-STATE")),t("D")))))) {
put(v(r("u0_AT-ASKIP-FSET")),r("u0_ACTIONA"),r("u0_GUESTNOA"),r("u0_WS-GUEST-ATTR"));
} else if ((((eq(v(r("u0_GM-MODE")),t("S")))))) {
put(v(r("u0_AT-UNPROT-FSET")),r("u0_ACTIONA"),r("u0_GUESTNOA"));
put(v(r("u0_AT-ASKIP-FSET")),r("u0_WS-GUEST-ATTR"));
} else if ((((eq(v(r("u0_GM-MODE")),t("A")))))) {
put(v(r("u0_AT-UNPROT-FSET")),r("u0_ACTIONA"),r("u0_WS-GUEST-ATTR"));
put(v(r("u0_AT-ASKIP-FSET")),r("u0_GUESTNOA"));
} else if (truth(true)) {
put(v(r("u0_AT-UNPROT-FSET")),r("u0_ACTIONA"),r("u0_GUESTNOA"),r("u0_WS-GUEST-ATTR"));
}
put(v(r("u0_WS-GUEST-ATTR")),r("u0_GLASTA"),r("u0_GFIRSTA"),r("u0_ADDR1A"),r("u0_ADDR2A"),r("u0_CITYA"),r("u0_POSTALA"),r("u0_COUNTRYA"),r("u0_PHONEA"),r("u0_EMAILA"),r("u0_LOYALTYA"));
if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("A")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_ACTIONA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_ACTIONL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("G")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_GUESTNOA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_GUESTNOL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("L")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_GLASTA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_GLASTL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("F")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_GFIRSTA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_GFIRSTL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("1")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_ADDR1A"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_ADDR1L"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("C")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_CITYA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_CITYL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("P")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_POSTALA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_POSTALL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("Y")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_COUNTRYA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_COUNTRYL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("H")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_PHONEA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_PHONEL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("E")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_EMAILA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_EMAILL"));
} else if ((((eq(v(r("u0_WS-ERROR-FIELD")),t("O")))))) {
put(v(r("u0_AT-UNPROT-BRT-FSET")),r("u0_LOYALTYA"));
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_LOYALTYL"));
} else if (truth(true)) {
put(v(r("u0_AT-CURSOR-LENGTH")),r("u0_ACTIONL"));
}
}
private void u0_p13_CHECK_ENTRIES(){
tick();
u0_p10_RECEIVE_SCREEN();
if ((eq(v(r("u0_GM-ACTION")),t("A")))) {
u0_p14_CHECK_ADD();
} else if ((eq(v(r("u0_GM-ACTION")),t("C")))) {
put(v(r("u0_GM-GUESTNO")),r("u0_WS-NUM-TEXT"));
u0_p46_PARSE_NUMBER();
if ((eq(v(r("u0_GM-MODE")),t("E"))) && (eq(v(r("u0_WS-NUM-FLAG")),t("G"))) && (cmp(v(r("u0_WS-NUM-VALUE")),v(r("u0_GM-SHOWN-GUESTNO")))==0)) {
u0_p15_CHECK_CHANGE();
} else {
u0_p16_SHOW_GUEST();
}
} else if ((eq(v(r("u0_GM-ACTION")),t("D"))) || (eq(v(r("u0_GM-ACTION")),t("I")))) {
u0_p16_SHOW_GUEST();
} else if (truth(true)) {
put(t("BI016E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("A"),r("u0_WS-ERROR-FIELD"));
}
put(t("D"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p14_CHECK_ADD(){
tick();
put(t("A"),r("u0_GM-MODE"));
put(fig(" "),r("u0_GM-GUESTNO"),r("u0_GM-OPEN"),r("u0_GM-TOTAL"));
put(fig("0"),r("u0_GM-SHOWN-GUESTNO"),r("u0_CA-GUEST-NO"));
init(r("u0_CA-COUNTERS"));
u0_p22_VALIDATE_GUEST();
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
put(t("A"),r("u0_CA-ACTION"));
put(t("C"),r("u0_CA-STATE"));
put(t("BI017I"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
}
}
private void u0_p15_CHECK_CHANGE(){
tick();
u0_p22_VALIDATE_GUEST();
if (((!((eq(v(r("u0_WS-ERROR-FIELD")),fig(" "))))))) {

} else if ((((cmp(v(r("u0_GM-GUEST")),v(r("u0_GM-READ-GUEST")))==0)))) {
put(t("BI007I"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
} else if (truth(true)) {
put(t("C"),r("u0_CA-ACTION"));
put(t("C"),r("u0_CA-STATE"));
put(t("BI017I"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
}
}
private void u0_p16_SHOW_GUEST(){
tick();
put(v(r("u0_GM-GUESTNO")),r("u0_WS-NUM-TEXT"));
u0_p46_PARSE_NUMBER();
if ((((eq(v(r("u0_WS-NUM-FLAG")),t("E")))))) {
u0_p21_CLEAR_GUEST();
put(t("BI009E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
} else if ((((eq(v(r("u0_WS-NUM-FLAG")),t("B"))) || (cmp(v(r("u0_WS-NUM-VALUE")),num("999999"))>0)))) {
u0_p21_CLEAR_GUEST();
put(t("BI025E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
} else if (truth(true)) {
put(v(r("u0_WS-NUM-VALUE")),r("u0_WS-GUEST-NO"));
u0_p43_READ_GUEST();
if ((eq(v(r("u0_WS-RECORD-STATE")),t("G")))) {
u0_p21_CLEAR_GUEST();
put(v(r("u0_WS-GUEST-NO")),r("u0_GM-GUESTNO"));
put(t("BI012E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
} else {
u0_p19_MOVE_GUEST();
u0_p25_COUNT_RESERVATIONS();
u0_p17_DECIDE_SHOWN_GUEST();
}
}
}
private void u0_p17_DECIDE_SHOWN_GUEST(){
tick();
if ((eq(v(r("u0_GM-ACTION")),t("C")))) {
put(t("E"),r("u0_GM-MODE"));
put(t("BI615I"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
} else if ((eq(v(r("u0_GM-ACTION")),t("D")))) {
put(t("S"),r("u0_GM-MODE"));
u0_p18_TEST_DELETE_RULES();
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
put(t("D"),r("u0_CA-ACTION"));
put(t("D"),r("u0_CA-STATE"));
put(t("BI018W"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
}
} else if (truth(true)) {
put(t("S"),r("u0_GM-MODE"));
put(t("BI615I"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
}
}
private void u0_p18_TEST_DELETE_RULES(){
tick();
if ((((cmp(v(r("u0_WS-OPEN-COUNT")),fig("0"))>0)))) {
put(t("BI613E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
} else if ((((cmp(v(r("u0_WS-TOTAL-COUNT")),fig("0"))>0)))) {
put(t("BI614E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
}
}
private void u0_p19_MOVE_GUEST(){
tick();
put(v(r("u0_WS-GUEST-NO")),r("u0_GM-GUESTNO"),r("u0_GM-SHOWN-GUESTNO"),r("u0_CA-GUEST-NO"));
put(v(r("u0_GST-LAST")),r("u0_GM-LAST"));
put(v(r("u0_GST-FIRST")),r("u0_GM-FIRST"));
put(v(r("u0_GST-ADDR1")),r("u0_GM-ADDR1"));
put(v(r("u0_GST-ADDR2")),r("u0_GM-ADDR2"));
put(v(r("u0_GST-CITY")),r("u0_GM-CITY"));
put(v(r("u0_GST-POSTAL")),r("u0_GM-POSTAL"));
put(v(r("u0_GST-COUNTRY")),r("u0_GM-COUNTRY"));
put(v(r("u0_GST-PHONE")),r("u0_GM-PHONE"));
put(v(r("u0_GST-EMAIL")),r("u0_GM-EMAIL"));
put(v(r("u0_GST-LOYALTY")),r("u0_GM-LOYALTY"));
put(v(r("u0_GM-GUEST")),r("u0_GM-READ-GUEST"));
u0_p20_KEEP_GUEST_COUNTER();
}
private void u0_p20_KEEP_GUEST_COUNTER(){
tick();
put(v(r("u0_GST-CHANGE-COUNT")),r("u0_CA-CNT-VALUE").at(i(v(r("u0_WS-SLOT-GST")))));
put(t("BIGST"),r("u0_CA-CNT-FILE").at(i(v(r("u0_WS-SLOT-GST")))));
put(v(r("u0_GM-GUESTNO")),r("u0_CA-CNT-KEY").at(i(v(r("u0_WS-SLOT-GST")))));
put(num("1"),r("u0_CA-COUNTER-USED"));
}
private void u0_p21_CLEAR_GUEST(){
tick();
put(fig(" "),r("u0_GM-GUEST"),r("u0_GM-OPEN"),r("u0_GM-TOTAL"),r("u0_GM-READ-GUEST"));
put(fig("0"),r("u0_GM-SHOWN-GUESTNO"),r("u0_CA-GUEST-NO"));
put(fig(" "),r("u0_GM-MODE"));
init(r("u0_CA-COUNTERS"));
}
private void u0_p22_VALIDATE_GUEST(){
tick();
if ((((cmp(v(r("u0_GM-LAST")),fig(" "))==0)))) {
put(t("L"),r("u0_WS-ERROR-FIELD"));
put(t("BI009E"),r("u0_ED-MSG-ID"));
} else if (((!(check(v(r("u0_GM-LAST").cut(i(num("1")),i(num("1")))),"ALPHABETIC"))))) {
put(t("L"),r("u0_WS-ERROR-FIELD"));
put(t("BI603E"),r("u0_ED-MSG-ID"));
} else if ((((cmp(v(r("u0_GM-FIRST")),fig(" "))==0)))) {
put(t("F"),r("u0_WS-ERROR-FIELD"));
put(t("BI009E"),r("u0_ED-MSG-ID"));
} else if ((((cmp(v(r("u0_GM-ADDR1")),fig(" "))==0)))) {
put(t("1"),r("u0_WS-ERROR-FIELD"));
put(t("BI009E"),r("u0_ED-MSG-ID"));
} else if ((((cmp(v(r("u0_GM-CITY")),fig(" "))==0)))) {
put(t("C"),r("u0_WS-ERROR-FIELD"));
put(t("BI009E"),r("u0_ED-MSG-ID"));
} else if ((((cmp(v(r("u0_GM-POSTAL")),fig(" "))==0)))) {
put(t("P"),r("u0_WS-ERROR-FIELD"));
put(t("BI009E"),r("u0_ED-MSG-ID"));
} else if (((!(check(v(r("u0_GM-COUNTRY")),"ALPHABETIC-UPPER")) || (cmp(v(r("u0_GM-COUNTRY").cut(i(num("1")),i(num("1")))),fig(" "))==0) || (cmp(v(r("u0_GM-COUNTRY").cut(i(num("2")),i(num("1")))),fig(" "))==0)))) {
put(t("Y"),r("u0_WS-ERROR-FIELD"));
put(t("BI604E"),r("u0_ED-MSG-ID"));
}
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
u0_p23_CHECK_PHONE();
if ((eq(v(r("u0_WS-TEXT-FLAG")),t("B")))) {
put(t("H"),r("u0_WS-ERROR-FIELD"));
put(t("BI605E"),r("u0_ED-MSG-ID"));
}
}
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
u0_p24_CHECK_EMAIL();
if ((eq(v(r("u0_WS-TEXT-FLAG")),t("B")))) {
put(t("E"),r("u0_WS-ERROR-FIELD"));
put(t("BI606E"),r("u0_ED-MSG-ID"));
}
}
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
if ((cmp(v(r("u0_GM-LOYALTY")),fig(" "))==0)) {
put(t("N"),r("u0_GM-LOYALTY"));
}
if (!(cmp(v(r("u0_GM-LOYALTY")),t("N"))==0) && !((cmp(v(r("u0_GM-LOYALTY")),t("S"))==0)) && !((cmp(v(r("u0_GM-LOYALTY")),t("G"))==0))) {
put(t("O"),r("u0_WS-ERROR-FIELD"));
put(t("BI607E"),r("u0_ED-MSG-ID"));
}
}
if (!((eq(v(r("u0_WS-ERROR-FIELD")),fig(" "))))) {
u0_p47_FORMAT_MESSAGE();
}
}
private void u0_p23_CHECK_PHONE(){
tick();
put(t("G"),r("u0_WS-TEXT-FLAG"));
put(num("1"),r("u0_WS-POS"));
while (!((cmp(v(r("u0_WS-POS")),n(r("u0_GM-PHONE").size))>0))) {
tick();
put(v(r("u0_GM-PHONE").cut(i(v(r("u0_WS-POS"))),i(num("1")))),r("u0_WS-CHAR"));
if (!(((cmp(v(r("u0_WS-CHAR")),t("0"))>=0 && cmp(v(r("u0_WS-CHAR")),t("9"))<=0) || eq(v(r("u0_WS-CHAR")),t(" ")) || eq(v(r("u0_WS-CHAR")),t("+")) || eq(v(r("u0_WS-CHAR")),t("-")) || eq(v(r("u0_WS-CHAR")),t("(")) || eq(v(r("u0_WS-CHAR")),t(")"))))) {
put(t("B"),r("u0_WS-TEXT-FLAG"));
}
put(calc(v(r("u0_WS-POS")),"+",num("1")),r("u0_WS-POS"));
}
}
private void u0_p24_CHECK_EMAIL(){
tick();
put(t("G"),r("u0_WS-TEXT-FLAG"));
if (!(cmp(v(r("u0_GM-EMAIL")),fig(" "))==0)) {
put(n(r("u0_GM-EMAIL").size),r("u0_WS-LENGTH"));
while (!(!(cmp(v(r("u0_GM-EMAIL").cut(i(v(r("u0_WS-LENGTH"))),i(num("1")))),fig(" "))==0))) {
tick();

put(calc(v(r("u0_WS-LENGTH")),"+",calc(num("0"),"-",num("1"))),r("u0_WS-LENGTH"));
}
put(fig("0"),r("u0_WS-AT-COUNT"),r("u0_WS-SPACE-COUNT"),r("u0_WS-AT-POS"));
tally(r("u0_WS-AT-COUNT"),v(r("u0_GM-EMAIL").cut(i(num("1")),i(v(r("u0_WS-LENGTH"))))),"ALL",t("@"),null);
tally(r("u0_WS-SPACE-COUNT"),v(r("u0_GM-EMAIL").cut(i(num("1")),i(v(r("u0_WS-LENGTH"))))),"ALL",fig(" "),null);
put(num("1"),r("u0_WS-POS"));
while (!((cmp(v(r("u0_WS-POS")),v(r("u0_WS-LENGTH")))>0) || (cmp(v(r("u0_WS-AT-POS")),fig("0"))>0))) {
tick();
if ((cmp(v(r("u0_GM-EMAIL").cut(i(v(r("u0_WS-POS"))),i(num("1")))),t("@"))==0)) {
put(v(r("u0_WS-POS")),r("u0_WS-AT-POS"));
}
put(calc(v(r("u0_WS-POS")),"+",num("1")),r("u0_WS-POS"));
}
if (((!(cmp(v(r("u0_WS-AT-COUNT")),num("1"))==0) || !(cmp(v(r("u0_WS-SPACE-COUNT")),fig("0"))==0) || (cmp(v(r("u0_WS-AT-POS")),num("1"))==0) || (cmp(v(r("u0_WS-AT-POS")),v(r("u0_WS-LENGTH")))==0)))) {
put(t("B"),r("u0_WS-TEXT-FLAG"));
} else if ((((cmp(v(r("u0_GM-EMAIL").cut(i(calc(v(r("u0_WS-AT-POS")),"+",num("1"))),i(num("1")))),t("."))==0) || (cmp(v(r("u0_GM-EMAIL").cut(i(v(r("u0_WS-LENGTH"))),i(num("1")))),t("."))==0)))) {
put(t("B"),r("u0_WS-TEXT-FLAG"));
} else if (truth(true)) {
put(fig("0"),r("u0_WS-DOT-COUNT"));
tally(r("u0_WS-DOT-COUNT"),v(r("u0_GM-EMAIL").cut(i(calc(v(r("u0_WS-AT-POS")),"+",num("1"))),i(calc(v(r("u0_WS-LENGTH")),"-",v(r("u0_WS-AT-POS")))))),"ALL",t("."),null);
if ((cmp(v(r("u0_WS-DOT-COUNT")),fig("0"))==0)) {
put(t("B"),r("u0_WS-TEXT-FLAG"));
}
}
}
}
private void u0_p25_COUNT_RESERVATIONS(){
tick();
put(fig("0"),r("u0_WS-OPEN-COUNT"),r("u0_WS-TOTAL-COUNT"));
put(v(r("u0_WS-GUEST-NO")),r("u0_WS-P1-GUEST"));
put(fig("0"),r("u0_WS-P1-ARRIVAL"),r("u0_WS-P1-NUMBER"));
response(browse(t("BIRSVP1"),v(r("u0_WS-P1-KEY")),i(n(r("u0_WS-P1-GUEST").size))),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if ((eq(v(r("u0_WS-RESP")),n(0)))) {
put(t("Y"),r("u0_WS-BROWSE-OPEN"));
put(t("N"),r("u0_WS-BROWSE-END"));
} else if ((eq(v(r("u0_WS-RESP")),n(13)))) {
put(t("N"),r("u0_WS-BROWSE-OPEN"));
put(t("Y"),r("u0_WS-BROWSE-END"));
} else if (truth(true)) {
put(t("COUNT-RESERVATIONS"),r("u0_ER-PARAGRAPH"));
put(t("STARTBR BIRSVP1"),r("u0_ER-COMMAND"));
put(t("BIRSVP1"),r("u0_ER-FILE"));
put(v(r("u0_WS-P1-KEY")),r("u0_ER-RIDFLD"));
u0_p51_FILE_FAILURE();
}
while (!((eq(v(r("u0_WS-BROWSE-END")),t("Y"))))) {
tick();
response(nextRow(t("BIRSVP1"),r("u0_BIRSV-REC"),r("u0_WS-P1-KEY"),r("u0_RSV-P1-KEY")),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if ((eq(v(r("u0_WS-RESP")),n(0)))) {
if (!(cmp(v(r("u0_RSV-GUEST")),v(r("u0_WS-GUEST-NO")))==0)) {
put(t("Y"),r("u0_WS-BROWSE-END"));
} else {
put(calc(v(r("u0_WS-TOTAL-COUNT")),"+",num("1")),r("u0_WS-TOTAL-COUNT"));
if ((eq(v(r("u0_RSV-STATUS")),t("B")) || eq(v(r("u0_RSV-STATUS")),t("I")))) {
put(calc(v(r("u0_WS-OPEN-COUNT")),"+",num("1")),r("u0_WS-OPEN-COUNT"));
}
}
} else if ((eq(v(r("u0_WS-RESP")),n(20)))) {
put(t("Y"),r("u0_WS-BROWSE-END"));
} else if (truth(true)) {
put(t("COUNT-RESERVATIONS"),r("u0_ER-PARAGRAPH"));
put(t("READNEXT BIRSVP1"),r("u0_ER-COMMAND"));
put(t("BIRSVP1"),r("u0_ER-FILE"));
put(v(r("u0_WS-P1-KEY")),r("u0_ER-RIDFLD"));
u0_p51_FILE_FAILURE();
}

}
if ((eq(v(r("u0_WS-BROWSE-OPEN")),t("Y")))) {
response(endBrowse(t("BIRSVP1")),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if (!(cmp(v(r("u0_WS-RESP")),n(0))==0)) {
put(t("COUNT-RESERVATIONS"),r("u0_ER-PARAGRAPH"));
put(t("ENDBR BIRSVP1"),r("u0_ER-COMMAND"));
put(t("BIRSVP1"),r("u0_ER-FILE"));
u0_p51_FILE_FAILURE();
}
put(t("N"),r("u0_WS-BROWSE-OPEN"));
}
u0_p26_SHOW_COUNTS();
}
private void u0_p26_SHOW_COUNTS(){
tick();
put(v(r("u0_WS-OPEN-COUNT")),r("u0_WS-COUNT-EDIT"));
put(v(r("u0_WS-COUNT-EDIT")),r("u0_GM-OPEN"));
put(v(r("u0_WS-TOTAL-COUNT")),r("u0_WS-COUNT-EDIT"));
put(v(r("u0_WS-COUNT-EDIT")),r("u0_GM-TOTAL"));
}
private void u0_p27_CONFIRM_UPDATE(){
tick();
if ((eq(v(r("u0_CTL-AUDIT-STATE")),t("R")))) {
put(t("BI004E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
} else {
put(v(r("u0_CA-STATE")),r("u0_WS-SAVED-STATE"));
put(t("E"),r("u0_CA-STATE"));
if ((((eq(v(r("u0_CA-ACTION")),t("A")))))) {
u0_p28_APPLY_ADD();
} else if ((((eq(v(r("u0_CA-ACTION")),t("C")))))) {
u0_p29_APPLY_CHANGE();
} else if (truth(true)) {
u0_p30_APPLY_DELETE();
}
}
put(t("D"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
}
private void u0_p28_APPLY_ADD(){
tick();
u0_p45_LOCK_CONTROL();
if ((eq(v(r("u0_CTL-AUDIT-STATE")),t("R")))) {
u0_p40_ROLL_BACK();
put(v(r("u0_WS-SAVED-STATE")),r("u0_CA-STATE"));
put(t("BI004E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
} else {
put(v(r("u0_CTL-NEXT-GUESTNO")),r("u0_WS-GUEST-NO"));
put(fig(" "),r("u0_BIGST-REC"));
u0_p35_MOVE_GUEST_FIELDS();
put(fig("0"),r("u0_GST-CHANGE-COUNT"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl APPLY-ADD EXEC CICS WRITE");
put(t("APPLY-ADD"),r("u0_ER-PARAGRAPH"));
put(t("WRITE BIGST"),r("u0_ER-COMMAND"));
put(t("BIGST"),r("u0_ER-FILE"));
put(v(r("u0_GST-NUMBER")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
put(calc(v(r("u0_CTL-NEXT-GUESTNO")),"+",num("1")),r("u0_CTL-NEXT-GUESTNO"));
put(v(r("u0_CTL-CHANGE-COUNT")),r("u0_WS-OLD-COUNT"));
u0_p37_NEXT_COUNT();
put(v(r("u0_WS-NEW-COUNT")),r("u0_CTL-CHANGE-COUNT"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl APPLY-ADD EXEC CICS REWRITE");
put(t("REWRITE BICTL"),r("u0_ER-COMMAND"));
put(t("BICTL"),r("u0_ER-FILE"));
put(v(r("u0_CTL-KEY")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
put(t("A"),r("u0_WS-AUDIT-ACTION"));
u0_p38_WRITE_AUDIT();
u0_p39_COMMIT_UPDATE();
u0_p34_MOVE_SAVED_GUEST();
put(fig("0"),r("u0_WS-OPEN-COUNT"),r("u0_WS-TOTAL-COUNT"));
u0_p26_SHOW_COUNTS();
put(t("BI609I"),r("u0_ED-MSG-ID"));
u0_p36_FORMAT_GUEST_MESSAGE();
}
}
private void u0_p29_APPLY_CHANGE(){
tick();
u0_p31_LOCK_CURRENT_GUEST();
if ((eq(v(r("u0_WS-RECORD-STATE")),t("F")))) {
u0_p35_MOVE_GUEST_FIELDS();
put(v(r("u0_GST-CHANGE-COUNT")),r("u0_WS-OLD-COUNT"));
u0_p37_NEXT_COUNT();
put(v(r("u0_WS-NEW-COUNT")),r("u0_GST-CHANGE-COUNT"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl APPLY-CHANGE EXEC CICS REWRITE");
put(t("APPLY-CHANGE"),r("u0_ER-PARAGRAPH"));
put(t("REWRITE BIGST"),r("u0_ER-COMMAND"));
put(t("BIGST"),r("u0_ER-FILE"));
put(v(r("u0_GST-NUMBER")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
put(t("C"),r("u0_WS-AUDIT-ACTION"));
u0_p38_WRITE_AUDIT();
u0_p39_COMMIT_UPDATE();
u0_p34_MOVE_SAVED_GUEST();
put(t("BI610I"),r("u0_ED-MSG-ID"));
u0_p36_FORMAT_GUEST_MESSAGE();
}
}
private void u0_p30_APPLY_DELETE(){
tick();
u0_p31_LOCK_CURRENT_GUEST();
if ((eq(v(r("u0_WS-RECORD-STATE")),t("F")))) {
u0_p25_COUNT_RESERVATIONS();
u0_p18_TEST_DELETE_RULES();
if ((eq(v(r("u0_WS-ERROR-FIELD")),fig(" ")))) {
gap("source/cobol-cics-vsam/cobol/bivo06.cbl APPLY-DELETE EXEC CICS DELETE");
put(t("APPLY-DELETE"),r("u0_ER-PARAGRAPH"));
put(t("DELETE BIGST"),r("u0_ER-COMMAND"));
put(t("BIGST"),r("u0_ER-FILE"));
put(v(r("u0_WS-GUEST-NO")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
put(t("D"),r("u0_WS-AUDIT-ACTION"));
u0_p38_WRITE_AUDIT();
u0_p39_COMMIT_UPDATE();
u0_p21_CLEAR_GUEST();
put(t("BI612I"),r("u0_ED-MSG-ID"));
u0_p36_FORMAT_GUEST_MESSAGE();
} else {
u0_p40_ROLL_BACK();
}
}
}
private void u0_p31_LOCK_CURRENT_GUEST(){
tick();
put(v(r("u0_CA-GUEST-NO")),r("u0_WS-GUEST-NO"));
put(v(r("u0_CA-CNT-VALUE").at(i(v(r("u0_WS-SLOT-GST"))))),r("u0_WS-SEEN-GST-COUNT"));
u0_p44_LOCK_GUEST();
if ((((eq(v(r("u0_WS-RECORD-STATE")),t("G")))))) {
u0_p32_SHOW_GUEST_GONE();
} else if (((!(cmp(v(r("u0_GST-CHANGE-COUNT")),v(r("u0_WS-SEEN-GST-COUNT")))==0)))) {
u0_p33_SHOW_CHANGED_GUEST();
put(t("G"),r("u0_WS-RECORD-STATE"));
}
}
private void u0_p32_SHOW_GUEST_GONE(){
tick();
u0_p40_ROLL_BACK();
u0_p21_CLEAR_GUEST();
put(t("BI010E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("G"),r("u0_WS-ERROR-FIELD"));
}
private void u0_p33_SHOW_CHANGED_GUEST(){
tick();
u0_p40_ROLL_BACK();
u0_p19_MOVE_GUEST();
u0_p25_COUNT_RESERVATIONS();
if ((eq(v(r("u0_CA-ACTION")),t("C")))) {
put(t("E"),r("u0_GM-MODE"));
} else {
put(t("S"),r("u0_GM-MODE"));
}
put(t("BI005E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
}
private void u0_p34_MOVE_SAVED_GUEST(){
tick();
put(v(r("u0_WS-GUEST-NO")),r("u0_GM-GUESTNO"),r("u0_GM-SHOWN-GUESTNO"),r("u0_CA-GUEST-NO"));
put(v(r("u0_GM-GUEST")),r("u0_GM-READ-GUEST"));
u0_p20_KEEP_GUEST_COUNTER();
put(t("E"),r("u0_GM-MODE"));
}
private void u0_p35_MOVE_GUEST_FIELDS(){
tick();
put(v(r("u0_WS-GUEST-NO")),r("u0_GST-NUMBER"));
put(v(r("u0_GM-LAST")),r("u0_GST-LAST"));
put(v(r("u0_GM-FIRST")),r("u0_GST-FIRST"));
put(v(r("u0_GM-ADDR1")),r("u0_GST-ADDR1"));
put(v(r("u0_GM-ADDR2")),r("u0_GST-ADDR2"));
put(v(r("u0_GM-CITY")),r("u0_GST-CITY"));
put(v(r("u0_GM-POSTAL")),r("u0_GST-POSTAL"));
put(v(r("u0_GM-COUNTRY")),r("u0_GST-COUNTRY"));
put(v(r("u0_GM-PHONE")),r("u0_GST-PHONE"));
put(v(r("u0_GM-EMAIL")),r("u0_GST-EMAIL"));
put(v(r("u0_GM-LOYALTY")),r("u0_GST-LOYALTY"));
}
private void u0_p36_FORMAT_GUEST_MESSAGE(){
tick();
put(fig(" "),r("u0_ED-VALUES"));
put(v(r("u0_WS-GUEST-NO")),r("u0_GM-GUESTNO"));
put(v(r("u0_GM-GUESTNO")),r("u0_ED-VALUE").at(i(num("1"))));
u0_p48_FORMAT_MESSAGE_VALUES();
}
private void u0_p37_NEXT_COUNT(){
tick();
if ((cmp(v(r("u0_WS-OLD-COUNT")),num("9999999"))==0)) {
put(fig("0"),r("u0_WS-NEW-COUNT"));
} else {
put(calc(v(r("u0_WS-OLD-COUNT")),"+",num("1")),r("u0_WS-NEW-COUNT"));
}
}
private void u0_p38_WRITE_AUDIT(){
tick();
init(r("u0_BIVCAUD"));
put(v(r("u0_WS-BUSINESS-DATE")),r("u0_AU-BUSINESS-DATE"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl WRITE-AUDIT expected literal, got EIBTRNID near AU-BUSINESS-DATE MOVE EIBTRNID TO AU-TRANSID MOVE WS-FUNCTION");
}
private void u0_p39_COMMIT_UPDATE(){
tick();
gap("source/cobol-cics-vsam/cobol/bivo06.cbl COMMIT-UPDATE EXEC CICS SYNCPOINT");
if (!(cmp(v(r("u0_WS-RESP")),n(0))==0)) {
put(t("COMMIT-UPDATE"),r("u0_ER-PARAGRAPH"));
put(t("SYNCPOINT"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
put(fig(" "),r("u0_CA-FILE-HOLD"));
}
private void u0_p40_ROLL_BACK(){
tick();
gap("source/cobol-cics-vsam/cobol/bivo06.cbl ROLL-BACK EXEC CICS SYNCPOINT");
if (!(cmp(v(r("u0_WS-RESP")),n(0))==0)) {
put(t("ROLL-BACK"),r("u0_ER-PARAGRAPH"));
put(t("SYNCPOINT ROLLBACK"),r("u0_ER-COMMAND"));
u0_p50_CICS_FAILURE();
}
}
private void u0_p41_UPDATES_ON_HOLD(){
tick();
u0_p40_ROLL_BACK();
put(t("H"),r("u0_CA-FILE-HOLD"));
put(v(r("u0_WS-SAVED-STATE")),r("u0_CA-STATE"));
put(t("BI004E"),r("u0_ED-MSG-ID"));
u0_p47_FORMAT_MESSAGE();
put(t("D"),r("u0_WS-SEND-MODE"));
u0_p11_SEND_SCREEN();
u0_p1_END_TASK();
}
private void u0_p42_CHECK_UPDATE_RESP(){
tick();
if ((eq(v(r("u0_WS-RESP")),n(0)))) {

} else if ((eq(v(r("u0_WS-RESP")),n(70))) || (eq(v(r("u0_WS-RESP")),n(16))) || (eq(v(r("u0_WS-RESP")),n(84)))) {
u0_p41_UPDATES_ON_HOLD();
} else if (truth(true)) {
u0_p51_FILE_FAILURE();
}
}
private void u0_p43_READ_GUEST(){
tick();
put(v(r("u0_WS-GUEST-NO")),r("u0_GST-NUMBER"));
response(read(t("BIGST"),v(r("u0_GST-NUMBER")),-1,r("u0_BIGST-REC")),r("u0_EIBRESP"),r("u0_WS-RESP"),r("u0_WS-RESP2"));
if ((eq(v(r("u0_WS-RESP")),n(0)))) {
put(t("F"),r("u0_WS-RECORD-STATE"));
} else if ((eq(v(r("u0_WS-RESP")),n(13)))) {
put(t("G"),r("u0_WS-RECORD-STATE"));
} else if (truth(true)) {
put(t("READ-GUEST"),r("u0_ER-PARAGRAPH"));
put(t("READ BIGST"),r("u0_ER-COMMAND"));
put(t("BIGST"),r("u0_ER-FILE"));
put(v(r("u0_GST-NUMBER")),r("u0_ER-RIDFLD"));
u0_p51_FILE_FAILURE();
}
}
private void u0_p44_LOCK_GUEST(){
tick();
put(v(r("u0_WS-GUEST-NO")),r("u0_GST-NUMBER"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl LOCK-GUEST EXEC CICS READ UPDATE");
if ((cmp(v(r("u0_WS-RESP")),n(13))==0)) {
put(t("G"),r("u0_WS-RECORD-STATE"));
} else {
put(t("LOCK-GUEST"),r("u0_ER-PARAGRAPH"));
put(t("READ BIGST UPDATE"),r("u0_ER-COMMAND"));
put(t("BIGST"),r("u0_ER-FILE"));
put(v(r("u0_GST-NUMBER")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
put(t("F"),r("u0_WS-RECORD-STATE"));
}
}
private void u0_p45_LOCK_CONTROL(){
tick();
put(num("1"),r("u0_CTL-KEY"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl LOCK-CONTROL EXEC CICS READ UPDATE");
put(t("LOCK-CONTROL"),r("u0_ER-PARAGRAPH"));
put(t("READ BICTL UPDATE"),r("u0_ER-COMMAND"));
put(t("BICTL"),r("u0_ER-FILE"));
put(v(r("u0_CTL-KEY")),r("u0_ER-RIDFLD"));
u0_p42_CHECK_UPDATE_RESP();
}
private void u0_p46_PARSE_NUMBER(){
tick();
put(fn("TRIM",v(r("u0_WS-NUM-TEXT"))),r("u0_WS-NUM-TEXT"));
put(fig("0"),r("u0_WS-NUM-DIGITS"),r("u0_WS-NUM-SPACES"),r("u0_WS-NUM-VALUE"));
tally(r("u0_WS-NUM-DIGITS"),v(r("u0_WS-NUM-TEXT")),"CHARACTERS",t(""),fig(" "));
tally(r("u0_WS-NUM-SPACES"),v(r("u0_WS-NUM-TEXT")),"ALL",fig(" "),null);
if ((((cmp(v(r("u0_WS-NUM-DIGITS")),fig("0"))==0)))) {
put(t("E"),r("u0_WS-NUM-FLAG"));
} else if (((!(cmp(calc(v(r("u0_WS-NUM-DIGITS")),"+",v(r("u0_WS-NUM-SPACES"))),n(r("u0_WS-NUM-TEXT").size))==0)))) {
put(t("B"),r("u0_WS-NUM-FLAG"));
} else if (((!(check(v(r("u0_WS-NUM-TEXT").cut(i(num("1")),i(v(r("u0_WS-NUM-DIGITS"))))),"NUMERIC"))))) {
put(t("B"),r("u0_WS-NUM-FLAG"));
} else if (truth(true)) {
put(t("G"),r("u0_WS-NUM-FLAG"));
put(fn("NUMVAL",v(r("u0_WS-NUM-TEXT").cut(i(num("1")),i(v(r("u0_WS-NUM-DIGITS")))))),r("u0_WS-NUM-VALUE"));
}
}
private void u0_p47_FORMAT_MESSAGE(){
tick();
put(fig(" "),r("u0_ED-VALUES"));
u0_p48_FORMAT_MESSAGE_VALUES();
}
private void u0_p48_FORMAT_MESSAGE_VALUES(){
tick();
put(t("M"),r("u0_ED-FUNCTION"));
u0_p49_CALL_EDIT_SERVICES();
put(v(r("u0_ED-MSG-LINE")),r("u0_WS-MESSAGE"));
}
private void u0_p49_CALL_EDIT_SERVICES(){
tick();
u1_run(r("u0_BIVCEDIT"));
}
private void u0_p50_CICS_FAILURE(){
tick();
put(t("C"),r("u0_ER-KIND"));
put(v(r("u0_WS-RESP")),r("u0_ER-RESP"));
put(v(r("u0_WS-RESP2")),r("u0_ER-RESP2"));
u0_p52_LEAVE_FOR_ERROR_HANDLER();
}
private void u0_p51_FILE_FAILURE(){
tick();
put(t("F"),r("u0_ER-KIND"));
put(v(r("u0_WS-RESP")),r("u0_ER-RESP"));
put(v(r("u0_WS-RESP2")),r("u0_ER-RESP2"));
u0_p52_LEAVE_FOR_ERROR_HANDLER();
}
private void u0_p52_LEAVE_FOR_ERROR_HANDLER(){
tick();
put(v(r("u0_WS-PROGRAM")),r("u0_ER-PROGRAM"));
put(v(r("u0_WS-FUNCTION")),r("u0_ER-FUNCTION"));
gap("source/cobol-cics-vsam/cobol/bivo06.cbl LEAVE-FOR-ERROR-HANDLER expected literal, got EIBTRNID near ER-FUNCTION MOVE EIBTRNID TO ER-TRANSID MOVE EIBTRMID");
}
private void u0_run() {
int pc=0;
try {
while(pc<53) {
try {
switch(pc++) {
case 0: u0_p0_GUEST_MAIN(); break;
case 1: u0_p1_END_TASK(); break;
case 2: u0_p2_START_GUEST(); break;
case 3: u0_p3_SET_CONTEXT(); break;
case 4: u0_p4_READ_CONTROL(); break;
case 5: u0_p5_RETURN_TO_MENU(); break;
case 6: u0_p6_CLEAR_SCREEN(); break;
case 7: u0_p7_LEAVE_CONFIRM(); break;
case 8: u0_p8_NOTHING_TO_CONFIRM(); break;
case 9: u0_p9_REJECT_KEY(); break;
case 10: u0_p10_RECEIVE_SCREEN(); break;
case 11: u0_p11_SEND_SCREEN(); break;
case 12: u0_p12_SET_ATTRIBUTES(); break;
case 13: u0_p13_CHECK_ENTRIES(); break;
case 14: u0_p14_CHECK_ADD(); break;
case 15: u0_p15_CHECK_CHANGE(); break;
case 16: u0_p16_SHOW_GUEST(); break;
case 17: u0_p17_DECIDE_SHOWN_GUEST(); break;
case 18: u0_p18_TEST_DELETE_RULES(); break;
case 19: u0_p19_MOVE_GUEST(); break;
case 20: u0_p20_KEEP_GUEST_COUNTER(); break;
case 21: u0_p21_CLEAR_GUEST(); break;
case 22: u0_p22_VALIDATE_GUEST(); break;
case 23: u0_p23_CHECK_PHONE(); break;
case 24: u0_p24_CHECK_EMAIL(); break;
case 25: u0_p25_COUNT_RESERVATIONS(); break;
case 26: u0_p26_SHOW_COUNTS(); break;
case 27: u0_p27_CONFIRM_UPDATE(); break;
case 28: u0_p28_APPLY_ADD(); break;
case 29: u0_p29_APPLY_CHANGE(); break;
case 30: u0_p30_APPLY_DELETE(); break;
case 31: u0_p31_LOCK_CURRENT_GUEST(); break;
case 32: u0_p32_SHOW_GUEST_GONE(); break;
case 33: u0_p33_SHOW_CHANGED_GUEST(); break;
case 34: u0_p34_MOVE_SAVED_GUEST(); break;
case 35: u0_p35_MOVE_GUEST_FIELDS(); break;
case 36: u0_p36_FORMAT_GUEST_MESSAGE(); break;
case 37: u0_p37_NEXT_COUNT(); break;
case 38: u0_p38_WRITE_AUDIT(); break;
case 39: u0_p39_COMMIT_UPDATE(); break;
case 40: u0_p40_ROLL_BACK(); break;
case 41: u0_p41_UPDATES_ON_HOLD(); break;
case 42: u0_p42_CHECK_UPDATE_RESP(); break;
case 43: u0_p43_READ_GUEST(); break;
case 44: u0_p44_LOCK_GUEST(); break;
case 45: u0_p45_LOCK_CONTROL(); break;
case 46: u0_p46_PARSE_NUMBER(); break;
case 47: u0_p47_FORMAT_MESSAGE(); break;
case 48: u0_p48_FORMAT_MESSAGE_VALUES(); break;
case 49: u0_p49_CALL_EDIT_SERVICES(); break;
case 50: u0_p50_CICS_FAILURE(); break;
case 51: u0_p51_FILE_FAILURE(); break;
case 52: u0_p52_LEAVE_FOR_ERROR_HANDLER(); break;
}
} catch(Jump j){pc=j.pc;}
}
} catch(Leave end) {}
}
private void u1_p0_EDIT_REQUEST(){
tick();
put(fig(" "),r("u1_ED-MSG-LINE"));
put(num("0"),r("u1_ED-RC"));
if ((((eq(v(r("u1_ED-FUNCTION")),t("D")))))) {
u1_p1_CHECK_SCREEN_DATE();
} else if ((((eq(v(r("u1_ED-FUNCTION")),t("T")))))) {
u1_p1_CHECK_SCREEN_DATE();
if ((eq(v(r("u1_ED-RC")),num("0")))) {
put(v(r("u1_WS-DATE-NUMBER")),r("u1_ED-DATE"));
} else {
put(fig("0"),r("u1_ED-DATE"));
}
} else if ((((eq(v(r("u1_ED-FUNCTION")),t("F")))))) {
u1_p3_SHOW_STORED_DATE();
} else if ((((eq(v(r("u1_ED-FUNCTION")),t("A")))))) {
u1_p4_CHECK_AMOUNT_TEXT();
} else if ((((eq(v(r("u1_ED-FUNCTION")),t("E")))))) {
u1_p7_SHOW_AMOUNT();
} else if ((((eq(v(r("u1_ED-FUNCTION")),t("M")))))) {
put(v(r("u1_ED-MSG-ID")),r("u1_WS-MSG-ID"));
u1_p8_BUILD_MESSAGE_LINE();
if ((eq(v(r("u1_WS-MSG-FLAG")),t("N")))) {
put(num("8"),r("u1_ED-RC"));
}
} else if (truth(true)) {
put(num("8"),r("u1_ED-RC"));
}
leave();
}
private void u1_p1_CHECK_SCREEN_DATE(){
tick();
if ((cmp(v(r("u1_ED-DATE-TEXT")),fig(" "))==0)) {
put(num("4"),r("u1_ED-RC"));
put(v(r("u1_WS-MSG-EMPTY")),r("u1_WS-MSG-ID"));
u1_p8_BUILD_MESSAGE_LINE();
} else {
put(v(r("u1_ED-DATE-TEXT")),r("u1_WS-SCREEN-DATE"));
if ((cmp(v(r("u1_WS-SD-DASH-1")),t("-"))==0) && (cmp(v(r("u1_WS-SD-DASH-2")),t("-"))==0) && (check(v(r("u1_WS-SD-YEAR")),"NUMERIC")) && (check(v(r("u1_WS-SD-MONTH")),"NUMERIC")) && (check(v(r("u1_WS-SD-DAY")),"NUMERIC"))) {
join(r("u1_WS-DATE-DIGITS"),null,v(r("u1_WS-SD-YEAR")),v(r("u1_WS-SD-MONTH")),v(r("u1_WS-SD-DAY")));
put(v(r("u1_WS-DATE-DIGITS")),r("u1_WS-DATE-NUMBER"));
if (!(cmp(fn("TEST-DATE-YYYYMMDD",v(r("u1_WS-DATE-NUMBER"))),fig("0"))==0)) {
u1_p2_REJECT_DATE();
}
} else {
u1_p2_REJECT_DATE();
}
}
}
private void u1_p2_REJECT_DATE(){
tick();
put(num("8"),r("u1_ED-RC"));
put(v(r("u1_WS-MSG-BAD-DATE")),r("u1_WS-MSG-ID"));
u1_p8_BUILD_MESSAGE_LINE();
}
private void u1_p3_SHOW_STORED_DATE(){
tick();
put(fig(" "),r("u1_ED-DATE-TEXT"));
if (!(cmp(v(r("u1_ED-DATE")),fig("0"))==0)) {
if ((cmp(fn("TEST-DATE-YYYYMMDD",v(r("u1_ED-DATE"))),fig("0"))==0)) {
put(v(r("u1_ED-DATE")),r("u1_WS-STORED-DATE"));
join(r("u1_ED-DATE-TEXT"),null,v(r("u1_WS-ST-YEAR")),t("-"),v(r("u1_WS-ST-MONTH")),t("-"),v(r("u1_WS-ST-DAY")));
} else {
put(num("8"),r("u1_ED-RC"));
}
}
}
private void u1_p4_CHECK_AMOUNT_TEXT(){
tick();
put(fig("0"),r("u1_ED-AMOUNT"));
if ((cmp(v(r("u1_ED-AMOUNT-TEXT")),fig(" "))==0)) {
put(num("4"),r("u1_ED-RC"));
put(v(r("u1_WS-MSG-EMPTY")),r("u1_WS-MSG-ID"));
u1_p8_BUILD_MESSAGE_LINE();
} else {
u1_p5_SCAN_AMOUNT_TEXT();
if ((eq(v(r("u1_WS-AMOUNT-FLAG")),t("G")))) {
put(fn("NUMVAL",v(r("u1_ED-AMOUNT-TEXT"))),r("u1_ED-AMOUNT"));
} else {
put(num("8"),r("u1_ED-RC"));
put(v(r("u1_WS-MSG-BAD-AMOUNT")),r("u1_WS-MSG-ID"));
u1_p8_BUILD_MESSAGE_LINE();
}
}
}
private void u1_p5_SCAN_AMOUNT_TEXT(){
tick();
put(fig("0"),r("u1_WS-LEADING"),r("u1_WS-TRAILING"),r("u1_WS-WHOLE-DIGITS"),r("u1_WS-CENT-DIGITS"),r("u1_WS-POINTS"));
put(t("G"),r("u1_WS-AMOUNT-FLAG"));
tally(r("u1_WS-LEADING"),v(r("u1_ED-AMOUNT-TEXT")),"LEADING",fig(" "),null);
tally(r("u1_WS-TRAILING"),fn("REVERSE",v(r("u1_ED-AMOUNT-TEXT"))),"LEADING",fig(" "),null);
put(calc(v(r("u1_WS-LEADING")),"+",num("1")),r("u1_WS-SCAN-POS"));
put(calc(n(r("u1_ED-AMOUNT-TEXT").size),"-",v(r("u1_WS-TRAILING"))),r("u1_WS-SCAN-END"));
put(v(r("u1_ED-AMOUNT-TEXT").cut(i(v(r("u1_WS-SCAN-POS"))),i(num("1")))),r("u1_WS-SCAN-CHAR"));
if ((eq(v(r("u1_WS-SCAN-CHAR")),t("+")) || eq(v(r("u1_WS-SCAN-CHAR")),t("-"))) && (eq(v(r("u1_ED-SIGN")),t("Y")))) {
put(calc(v(r("u1_WS-SCAN-POS")),"+",num("1")),r("u1_WS-SCAN-POS"));
}
put(v(r("u1_WS-SCAN-POS")),r("u1_WS-SCAN-POS"));
while (!((cmp(v(r("u1_WS-SCAN-POS")),v(r("u1_WS-SCAN-END")))>0) || (eq(v(r("u1_WS-AMOUNT-FLAG")),t("B"))))) {
tick();
u1_p6_SCAN_AMOUNT_CHAR();
put(calc(v(r("u1_WS-SCAN-POS")),"+",num("1")),r("u1_WS-SCAN-POS"));
}
if ((cmp(v(r("u1_WS-POINTS")),num("1"))>0) || (cmp(v(r("u1_WS-WHOLE-DIGITS")),num("7"))>0) || (cmp(v(r("u1_WS-CENT-DIGITS")),num("2"))>0) || (cmp(calc(v(r("u1_WS-WHOLE-DIGITS")),"+",v(r("u1_WS-CENT-DIGITS"))),fig("0"))==0)) {
put(t("B"),r("u1_WS-AMOUNT-FLAG"));
}
}
private void u1_p6_SCAN_AMOUNT_CHAR(){
tick();
put(v(r("u1_ED-AMOUNT-TEXT").cut(i(v(r("u1_WS-SCAN-POS"))),i(num("1")))),r("u1_WS-SCAN-CHAR"));
if (((((cmp(v(r("u1_WS-SCAN-CHAR")),t("0"))>=0 && cmp(v(r("u1_WS-SCAN-CHAR")),t("9"))<=0)) && (cmp(v(r("u1_WS-POINTS")),fig("0"))==0)))) {
put(calc(v(r("u1_WS-WHOLE-DIGITS")),"+",num("1")),r("u1_WS-WHOLE-DIGITS"));
} else if (((((cmp(v(r("u1_WS-SCAN-CHAR")),t("0"))>=0 && cmp(v(r("u1_WS-SCAN-CHAR")),t("9"))<=0))))) {
put(calc(v(r("u1_WS-CENT-DIGITS")),"+",num("1")),r("u1_WS-CENT-DIGITS"));
} else if ((((eq(v(r("u1_WS-SCAN-CHAR")),t(".")))))) {
put(calc(v(r("u1_WS-POINTS")),"+",num("1")),r("u1_WS-POINTS"));
} else if (truth(true)) {
put(t("B"),r("u1_WS-AMOUNT-FLAG"));
}
}
private void u1_p7_SHOW_AMOUNT(){
tick();
put(v(r("u1_ED-AMOUNT")),r("u1_WS-AMOUNT-EDITED"));
put(fig("0"),r("u1_WS-LEADING"));
tally(r("u1_WS-LEADING"),v(r("u1_WS-AMOUNT-EDITED")),"LEADING",fig(" "),null);
put(v(r("u1_WS-AMOUNT-EDITED").cut(i(calc(v(r("u1_WS-LEADING")),"+",num("1"))),-1)),r("u1_ED-AMOUNT-TEXT"));
}
private void u1_p8_BUILD_MESSAGE_LINE(){
tick();
put(t("N"),r("u1_WS-MSG-FLAG"));
int tmp1=1;
for (;tmp1<=122;tmp1++) {
put(n(tmp1),r("u1_BIVCMSGS-X"));
if ((cmp(v(r("u1_BIVCMSGS-ID").at(i(v(r("u1_BIVCMSGS-X"))))),v(r("u1_WS-MSG-ID")))==0)) {
put(t("Y"),r("u1_WS-MSG-FLAG"));
put(v(r("u1_BIVCMSGS-TEXT").at(i(v(r("u1_BIVCMSGS-X"))))),r("u1_WS-MSG-TEXT"));
break;
}
}
if (tmp1>122) {

}
put(fig(" "),r("u1_ED-MSG-LINE"));
if ((eq(v(r("u1_WS-MSG-FLAG")),t("Y")))) {
put(num("1"),r("u1_WS-LINE-PTR"),r("u1_WS-TEXT-PTR"));
put(fig("0"),r("u1_WS-VALUE-NO"),r("u1_WS-TRAILING"));
join(r("u1_ED-MSG-LINE"),r("u1_WS-LINE-PTR"),v(r("u1_WS-MSG-ID")),t(" "));
tally(r("u1_WS-TRAILING"),fn("REVERSE",v(r("u1_WS-MSG-TEXT"))),"LEADING",fig(" "),null);
put(calc(n(r("u1_WS-MSG-TEXT").size),"-",v(r("u1_WS-TRAILING"))),r("u1_WS-TEXT-LEN"));
while (!((cmp(v(r("u1_WS-TEXT-PTR")),v(r("u1_WS-TEXT-LEN")))>0))) {
tick();
u1_p9_COPY_TEXT_PIECE();

}
}
}
private void u1_p9_COPY_TEXT_PIECE(){
tick();
put(fig(" "),r("u1_WS-PIECE-END"));
put(fig("0"),r("u1_WS-PIECE-LEN"));
split(r("u1_WS-PIECE"),r("u1_WS-TEXT-PTR"),v(r("u1_WS-MSG-TEXT").cut(i(num("1")),i(v(r("u1_WS-TEXT-LEN"))))),t("{{"),r("u1_WS-PIECE-END"),r("u1_WS-PIECE-LEN"));
if ((cmp(v(r("u1_WS-PIECE-LEN")),fig("0"))>0)) {
join(r("u1_ED-MSG-LINE"),r("u1_WS-LINE-PTR"),v(r("u1_WS-PIECE").cut(i(num("1")),i(v(r("u1_WS-PIECE-LEN"))))));
}
if ((cmp(v(r("u1_WS-PIECE-END")),t("{{"))==0)) {
split(r("u1_WS-NAME"),r("u1_WS-TEXT-PTR"),v(r("u1_WS-MSG-TEXT").cut(i(num("1")),i(v(r("u1_WS-TEXT-LEN"))))),t("}}"),null,null);
put(calc(v(r("u1_WS-VALUE-NO")),"+",num("1")),r("u1_WS-VALUE-NO"));
if (!(cmp(v(r("u1_WS-VALUE-NO")),v(r("u1_WS-VALUE-COUNT")))>0)) {
u1_p10_COPY_VALUE();
}
}
}
private void u1_p10_COPY_VALUE(){
tick();
put(fig("0"),r("u1_WS-TRAILING"));
tally(r("u1_WS-TRAILING"),fn("REVERSE",v(r("u1_ED-VALUE").at(i(v(r("u1_WS-VALUE-NO")))))),"LEADING",fig(" "),null);
put(calc(n(r("u1_ED-VALUE").at(i(v(r("u1_WS-VALUE-NO")))).size),"-",v(r("u1_WS-TRAILING"))),r("u1_WS-VALUE-LEN"));
if ((cmp(v(r("u1_WS-VALUE-LEN")),fig("0"))>0)) {
join(r("u1_ED-MSG-LINE"),r("u1_WS-LINE-PTR"),v(r("u1_ED-VALUE").at(i(v(r("u1_WS-VALUE-NO")))).cut(i(num("1")),i(v(r("u1_WS-VALUE-LEN"))))));
}
}
private void u1_run(R a0) {
store(r("u1_BIVCEDIT"),raw(a0));
int pc=0;
try {
while(pc<11) {
try {
switch(pc++) {
case 0: u1_p0_EDIT_REQUEST(); break;
case 1: u1_p1_CHECK_SCREEN_DATE(); break;
case 2: u1_p2_REJECT_DATE(); break;
case 3: u1_p3_SHOW_STORED_DATE(); break;
case 4: u1_p4_CHECK_AMOUNT_TEXT(); break;
case 5: u1_p5_SCAN_AMOUNT_TEXT(); break;
case 6: u1_p6_SCAN_AMOUNT_CHAR(); break;
case 7: u1_p7_SHOW_AMOUNT(); break;
case 8: u1_p8_BUILD_MESSAGE_LINE(); break;
case 9: u1_p9_COPY_TEXT_PIECE(); break;
case 10: u1_p10_COPY_VALUE(); break;
}
} catch(Jump j){pc=j.pc;}
}
} catch(Leave end) {}
store(a0,raw(r("u1_BIVCEDIT")));
}
public Port.Frame step(String key,String id,Port.Store store) {
if(!key.equals("OPEN") && !key.equals("LOOKUP")) gap("key "+key);
db=store; input=id; sent=false; memory=startup.clone(); scans.clear(); fuel=2000000;
if(key.equals("OPEN")) {context="";frame=null;}
put(n(context.length()),r("u0_EIBCALEN"));
put(t("}"),r("u0_EIBAID"));
store(r("u0_DFHCOMMAREA"),context);
u0_run();
if(!sent) gap("no SEND MAP");
return frame;
}
}
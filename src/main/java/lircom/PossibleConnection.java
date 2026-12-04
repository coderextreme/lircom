/*
 * PossibleConnection.java
 *
 * Created on February 17, 2005, 9:05 PM
 */

package lircom;

/**
 *
 * @author carlsonj
 */
public class PossibleConnection {
    
    /** Creates a new instance of PossibleConnection */
    public PossibleConnection() {
    }
	String proto;
	String host;
	String port;
        String nick;
        String date;
        boolean connected;
	static java.util.HashMap<Object, PossibleConnection> pcons = new java.util.HashMap<Object, PossibleConnection>();
        ClientOnServer client;
	public PossibleConnection(String proto, String host, String port, String nick, String date) {
		this.proto = proto;
		this.host = host;
		this.port = port;
                this.nick = nick;
                this.date = date;
                this.connected = false;
                if (get(proto+"|"+host+"|"+port+"|"+nick) == null) {
                    add(this);
                }
	}
        static public void add(PossibleConnection con) {
           System.err.println("Adding "+con.proto+" "+con.host+" "+con.port+" "+con.nick);
           pcons.put(con.proto+"|"+con.host+"|"+con.port+"|"+con.nick, con);
        }
        static java.util.Iterator<Object> iterator() {
                return pcons.keySet().iterator();
        }
        static PossibleConnection get(Object str) {
                System.err.println("Get "+str);
                return pcons.get(str);
        }
        static PossibleConnection get(String proto, String host, String port, String nick) {
                PossibleConnection o = get(proto+"|"+host+"|"+port+"|"+nick);
                if (o != null) {
                    return o;
                } else {
                    return new PossibleConnection(proto, host, port, nick, "");
                }
        }
}

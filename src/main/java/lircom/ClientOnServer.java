/*
 * ClientOnServer.java
 *
 * Created on February 13, 2005, 7:21 PM
 */

package lircom;

import java.net.*;
import java.util.*;
import java.io.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class ClientOnServer extends Thread implements Errors {
	protected InputStream input;
	protected PrintWriter output;
	protected static HashMap<Long,ClientOnServer> clients = new HashMap<Long,ClientOnServer>();
	long clientno;
	String addressportclient;
	static long cs = 0;
        private String clientnick = "ClientOnServer";
        PossibleConnection pcon = null;
	private PrintStream logStream = System.err;
	private void log(String message) {
		logStream.println(getNick()+": "+message);
	}
	private void log(Exception e) {
		e.printStackTrace(logStream);
	}
        public ClientOnServer() throws Exception {
	    synchronized (clients) {
		    clientno = System.currentTimeMillis()+cs;
		    cs++;
	    }
            clients.put(clientno, this);
            addressportclient = getLocation();
        }
        public String getAddressPortClient() {
            return addressportclient;
        }
        public void setNick(String nick) throws Exception {
            clientnick = nick;
            addressportclient = getLocation();
        }
        public String getNick() {
                return clientnick;
        }
        public void setInputStream(InputStream is) {
                input = is;
        }
        public void setOutputStream(OutputStream os) {
            	output = new PrintWriter(os);
        }
	public ClientOnServer(InputStream is, OutputStream os) throws Exception {
                this();
		setInputStream(is);
                setOutputStream(os);
	}
        public ClientOnServer(String proto, String host, int port) throws Exception {
            this();
            Socket client = new Socket(host, port);
            setInputStream(client.getInputStream());
            setOutputStream(client.getOutputStream());
        }
        public ClientOnServer(String host, int port) throws Exception {
            this();
            Socket client = new Socket(host, port);
            setInputStream(client.getInputStream());
            setOutputStream(client.getOutputStream());
        }
        public void connect(String host, int port) throws Exception {
            Socket client = new Socket(host, port);
            setInputStream(client.getInputStream());
            setOutputStream(client.getOutputStream());
        }
        public void connect(String proto, String host, int port) throws Exception {
            Socket client = new Socket(host, port);
            setInputStream(client.getInputStream());
            setOutputStream(client.getOutputStream());
        }
	// for actual clients agent on the server
	public ClientOnServer(Socket client) throws Exception {
                this(client.getInputStream(), client.getOutputStream());
	}
        public void close() throws Exception {
            try {
                if (input != null) {
                    input.close();
                }
                if (output != null) {
                    output.close();
                }
            } catch (Exception e) {
		log("Error closing socket");
                log(e);
            }
            clients.remove(this.clientno);
	    if (clients.size() == 0) {
		System.exit(0);
	    }
        }
	public void run() {
                        
		try (BufferedReader br = new BufferedReader(new InputStreamReader(input))){
			String line = null;
                        /*
			int c = -1;
			StringBuffer sb = new StringBuffer();
			while (input != null && (c = input.read()) != -1) {
                                if (c == '\0') {
                                    continue; // discard nulls for now
                                }
				if (c != '\n') {
					sb.append((char)c);
                                        log((int)c+"_____________"+sb);
                                        logStream.flush();
					continue;
				}
				
				line = sb.toString();
                                sb = new StringBuffer();
                         */
			/*
			JsonNode node = null;
			do {
				ObjectMapper mapper = new ObjectMapper();
				try {
					node = mapper.readTree(input);
				} catch (SocketException disc) {
					log(disc);
					// reconnect();
					node = null;
				}
				if (node != null && !"".equals(node.toString().trim())) {
					log(node.toString());
					processNode(node);
				}
			} while (node != null);
			*/
			synchronized(br) {
				while ((line = br.readLine()) != null) {
					try {
					    if (line.trim().equals("")) {
						continue;
					    }
					    // log("received in ClientOnServer "+line);
					    processLine(line);
					} catch (ClientException ce) {
					    log(ce);
					}
				
				}
			}
		} catch (SocketException e) {
			log("SocketException while reading. Closed");
			// log(e);
		} catch (IOException e) {
			log("IOException while reading");
			log(e);
		} catch (Exception e) {
			log("Exception while reading");
			log(e);
		}
	    	try {
			this.close();
	    	} catch (Exception ex) {
		    	log("Error closing "+ex.getMessage());
	    	}
	}
	public Message processNode(JsonNode node) throws Exception {
		if (node != null) {
			log("processing node "+node);
			Message m = Message.parse(node);
			return processMessage(m);
		} else {
			return null;
		}
	}
	public Message processLine(String line) throws Exception {
		if (line != null) {
			// log("processing line "+line);
			/*
			ObjectMapper mapper = new ObjectMapper();
			JsonNode node = mapper.readTree(line);
			return processNode(node);
			*/
			Message m = Message.parse(line);
			return processMessage(m);
		} else {
			return null;
		}
	}
	public Message processMessage(Message m) throws Exception {
		if (!seenMessage(m, server_messages)) {
			// log("not seen message "+m.message);
			try {
				HashMap<Long,ClientOnServer> rec = prepareToSend(m);
				send(m, rec);
			} catch (Message msge) {
				messageException(msge);
			}
			return m;
		} else {
			return null;
		}
	}
        
	public HashMap<Long,ClientOnServer>  prepareToSend(Message m) throws Exception, Message {
		// add from this client
		String from = m.from;
		prependFrom(m);
		HashMap<Long,ClientOnServer> rec = new HashMap<Long,ClientOnServer>(); // hashtable of client #s
		Iterator<String> i = m.rec.keySet().iterator();
		HashMap<String,String> newrec = new HashMap<String,String>();
		while (i.hasNext()) { // go through existing list
			String to = i.next();
			if (to.equals("*")) {
				// log("Adding ALL Clients");
				newrec.put("*", "*"); // send to who is left
				rec = (HashMap<Long,ClientOnServer>)(clients.clone());
				// rec.remove(clientno);
				break;
			} else {
			    log("Not broadcast");
			    String recstr = to;
			    int aftercomma = 0;
			    String left = to;
			    do {
				//log("recstr is "+recstr);
				int comma = to.indexOf(",", aftercomma);
				
				if (comma > aftercomma) {
				    recstr = to.substring(aftercomma, comma);
				    aftercomma = comma+1;
				    left = to.substring(aftercomma);
				} else {
				    recstr = to.substring(aftercomma);
				    left = "";
				    break;
				}
			    } while (recstr.equals(getAddressPortClient()));
			    log("Someone left "+left);
			    newrec.put(left, left); // send to who is left
			    log("recstr is "+recstr);
			    int colon = recstr.lastIndexOf(":");
			    if (colon >= 0) {
			    	recstr = recstr.substring(colon+1);
			    }
			    if (recstr.trim().equals("")) {
			    	return new HashMap<Long,ClientOnServer>();
			    }
			    log("recstr is "+recstr);
			    ClientOnServer r = clients.get(Long.valueOf(recstr));
			    if (r != null) {
			    	log("Recipient is "+recstr);
			    	rec.put(r.clientno, r);
			    } else {
			    	log("Recipient not found "+recstr);
			    }
			}
		}
		m.rec = newrec;
		return rec;
	}
        public void prependFrom(Message m) {
            if (m.from.length() > 0) {
                if (m.from.indexOf(getAddressPortClient()) < 0) {
                    m.from = getAddressPortClient()+","+m.from;
                }
            } else {
                m.from = getAddressPortClient();
            }
        }
	public void send(String line) throws Exception {
		//log("Receiving in core client on server "+line);
                try {
                    if (output != null) {
                        output.println(line);
                        output.flush();
                    } else {
                        // log("output is null..."+line);
                    }
                } catch (Exception e) {
                    try {
                        close();
                    } catch (Exception ex) {
                            log("Error closing "+ex.getMessage());
                    }
                    throw e;
                }
	}
        public void send(Message m, HashMap<Long, ClientOnServer> recipient) throws Exception {
            if (recipient != null && recipient.size() > 0) {
                Iterator<Long> i = recipient.keySet().iterator();
                ClientException ce = new ClientException();
                while (i.hasNext()) {
                        Long ci = i.next();
                        ClientOnServer c = clients.get(ci);
                        try {
                            //log("Official send:");
			    if (c != this && c != null) {
				    send(m, c);
			    }
                        } catch (Exception e) {
                            ce.add(ci);
			    log(e);
                        }
                }
                if (ce.doThrow()) {
                        throw ce;
                }
            } else {
                log("No recipient found in message");
            }                 
        }
        private static HashMap<String, Message> server_messages = new HashMap<String, Message>();
        public synchronized boolean seenMessage(Message m, HashMap<String, Message> messages) {
	    if (m == null) {
		    log("Message m is null in seenMessage");
		    return true;
	    }
            String umsg = m.timestamp+","+m.sequenceno+","+m.nick+","+getNick();
            Iterator<String> i = messages.keySet().iterator();
            ArrayList<String> removes = new ArrayList<String>();
            while (i.hasNext()) {
                String sumsg = i.next();
		String umsgc = umsg.substring(0, umsg.lastIndexOf(","));
		String sumsgc = sumsg.substring(0, sumsg.lastIndexOf(","));
                //log("sumsg "+sumsg+" umsg "+umsg);
                if (umsg.equals(sumsg)) {
                    return true;
                } else {
                    //log("******"+umsg+" not equal to "+sumsg+" sending for the first time");
		}
                int comma = sumsg.indexOf(",");
                long msgtime = Long.parseLong(sumsg.substring(0, comma));
                if (System.currentTimeMillis() - msgtime > 30000) { // save messages for 30 seconds
                    removes.add(sumsg);
                }
            }
            ListIterator<String> j = removes.listIterator();
            while (j.hasNext()) {
                String sumsg = j.next();
                // log("Removing "+sumsg);
                messages.remove(sumsg);
            }
            // log("Saving "+umsg);
            messages.put(umsg, m);
            return false;
        }
        public synchronized void send(Message m) throws Exception {
		// log("sending to server "+m.generate());
		send(m.generate());
	}
        public synchronized void send(Message m, ClientOnServer c) throws Exception {
	    // log("writing to "+c.getNick()+" "+m.generate());
            c.send(m.generate());
        }
	public String getLocation() throws Exception {
	    try {
		Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
		while (nis != null && nis.hasMoreElements()) {
		    NetworkInterface ni = nis.nextElement();
		    if (!ni.getName().equals("lo")) {
			Enumeration<InetAddress> ias = ni.getInetAddresses();
			while (ias.hasMoreElements()) {
			    InetAddress ia = ias.nextElement();
			    return ia + ":" + clientno;
			}
		    }
		}
	    } catch (SocketException e) {
		// CheerpJ/browser sandbox: interface enumeration unsupported.
		// Fall through to the fallback below.
	    }
	    // Fallback: no usable interface (browser, or no network).
	    // Keep the same "address:clientno" shape so downstream parsing still works.
	    return "/" + java.util.UUID.randomUUID() + ":" + clientno;
	}
        
	public void messageException(Message m) {
		try {
			HashMap<Long,ClientOnServer> rec = prepareToSend(m);
			send(m, rec);
		} catch (Message msge) {
			log(msge.generate());
		} catch (Exception e) {
			log(e);
		}
	}
}

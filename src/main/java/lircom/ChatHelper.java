package lircom;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.io.IOException;
import java.lang.UnsatisfiedLinkError;

public class ChatHelper {
	Chat chat = null;
	public Chat getChat() {
		return chat;
	}
	public ChatHelper(String proto, String classname) {
		WsBridge b = null;
		if (proto != null && (proto.equals("ws") || proto.equals("wss"))) {
			try {
				b = new WsBridge(proto+"://echo.websocket.org/");
			} catch (IOException | UnsatisfiedLinkError iox) {
				System.err.println("Can't connect to websocket currently, continuing with TCP--try non-web browser version");
			}
		}
		try {
			Class<? extends lircom.Chat> cls = Class.forName(classname).asSubclass(Chat.class);

			Constructor<? extends lircom.Chat> ctor = cls.getConstructor();
			if (b != null) {
				chat = ctor.newInstance(b.in(), b.out);
			} else {
				chat = ctor.newInstance(); 
			}
		} catch (Exception e1) {
			try {
				chat = new Chat(b.in(), b.out);
			} catch (Exception e2) {
				try {
					chat = new Chat();
				} catch (Exception e3) {
					e3.printStackTrace(System.err);
					chat = null;
				}
			}
		}
	}
}

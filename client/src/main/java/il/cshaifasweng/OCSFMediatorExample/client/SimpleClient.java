
package il.cshaifasweng.OCSFMediatorExample.client;

import org.greenrobot.eventbus.EventBus;

import il.cshaifasweng.OCSFMediatorExample.client.ocsf.AbstractClient;
import il.cshaifasweng.OCSFMediatorExample.entities.GameMessage;

import java.io.IOException;

public class SimpleClient extends AbstractClient {

	private static SimpleClient client = null;

	private SimpleClient(String host, int port) {
		super(host, port);
	}

	public static SimpleClient getClient() {

		if (client == null) {
			client = new SimpleClient("localhost", 3000);
		}

		return client;
	}

	public static SimpleClient getClient(String host, int port) {

		if (client == null) {
			client = new SimpleClient(host, port);
		} else if (!client.isConnected()) {
			client.setHost(host);
			client.setPort(port);
		}

		return client;
	}

	@Override
	protected void handleMessageFromServer(Object msg) {

		if (msg instanceof GameMessage) {

			GameMessage message = (GameMessage) msg;

			EventBus.getDefault().post(message);

		} else {
			System.out.println(msg);
		}
	}

	public void sendMove(int row, int col) throws IOException {

		GameMessage message = new GameMessage("MOVE", row, col);

		sendToServer(message);
	}

	@Override
	protected void connectionClosed() {

		GameMessage message = new GameMessage("DISCONNECTED");

		message.setStatus("Disconnected from server.");

		EventBus.getDefault().post(message);
	}

	@Override
	protected void connectionException(Exception exception) {

		GameMessage message = new GameMessage("DISCONNECTED");

		message.setStatus("Connection to server lost.");

		EventBus.getDefault().post(message);
	}
}

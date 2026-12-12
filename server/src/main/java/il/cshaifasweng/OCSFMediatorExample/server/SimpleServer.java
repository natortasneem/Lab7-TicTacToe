
package il.cshaifasweng.OCSFMediatorExample.server;

import il.cshaifasweng.OCSFMediatorExample.server.ocsf.AbstractServer;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.ConnectionToClient;
import il.cshaifasweng.OCSFMediatorExample.entities.GameMessage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SimpleServer extends AbstractServer {

	private final List<ConnectionToClient> players = new ArrayList<>();

	private final String[][] board = new String[3][3];

	private final Random random = new Random();

	private ConnectionToClient playerX;
	private ConnectionToClient playerO;

	private String currentTurn;

	private boolean gameActive = false;

	public SimpleServer(int port) {
		super(port);
		clearBoard();
	}

	@Override
	protected void serverStarted() {
		System.out.println("Server is listening on port " + getPort());
	}

	@Override
	protected synchronized void clientConnected(ConnectionToClient client) {

		if (players.size() >= 2) {
			sendStatus(client, "Server is full.");
			return;
		}

		players.add(client);

		System.out.println("Player connected. Players: " + players.size());

		if (players.size() == 1) {
			sendStatus(client, "Waiting for another player...");
		} else {
			startGame();
		}
	}

	private void startGame() {

		clearBoard();

		if (random.nextBoolean()) {
			playerX = players.get(0);
			playerO = players.get(1);
		} else {
			playerX = players.get(1);
			playerO = players.get(0);
		}

		currentTurn = random.nextBoolean() ? "X" : "O";

		gameActive = true;

		broadcastGameState("START", "Game started!");

		System.out.println("Game started. First turn: " + currentTurn);
	}

	@Override
	protected synchronized void handleMessageFromClient(
			Object msg, ConnectionToClient client) {

		if (!(msg instanceof GameMessage)) {
			return;
		}

		GameMessage message = (GameMessage) msg;

		if ("MOVE".equals(message.getType())) {
			handleMove(message, client);
		}
	}

	private void handleMove(
			GameMessage message, ConnectionToClient client) {

		if (!gameActive) {
			sendStatus(client, "The game is not active.");
			return;
		}

		String symbol;

		if (client == playerX) {
			symbol = "X";
		} else if (client == playerO) {
			symbol = "O";
		} else {
			return;
		}

		if (!symbol.equals(currentTurn)) {
			sendStatus(client, "It is not your turn!");
			return;
		}

		int row = message.getRow();
		int col = message.getCol();

		if (row < 0 || row >= 3 || col < 0 || col >= 3) {
			sendStatus(client, "Invalid move.");
			return;
		}

		if (!board[row][col].isEmpty()) {
			sendStatus(client, "This cell is already occupied.");
			return;
		}

		board[row][col] = symbol;

		if (checkWinner(symbol)) {

			gameActive = false;

			broadcastGameState("END", symbol + " wins!");

			System.out.println(symbol + " wins!");

		} else if (isBoardFull()) {

			gameActive = false;

			broadcastGameState("END", "Draw!");

			System.out.println("Game ended in a draw.");

		} else {

			currentTurn = symbol.equals("X") ? "O" : "X";

			broadcastGameState("UPDATE", "Game in progress");
		}
	}

	private boolean checkWinner(String symbol) {

		for (int i = 0; i < 3; i++) {

			if (board[i][0].equals(symbol)
					&& board[i][1].equals(symbol)
					&& board[i][2].equals(symbol)) {
				return true;
			}

			if (board[0][i].equals(symbol)
					&& board[1][i].equals(symbol)
					&& board[2][i].equals(symbol)) {
				return true;
			}
		}

		if (board[0][0].equals(symbol)
				&& board[1][1].equals(symbol)
				&& board[2][2].equals(symbol)) {
			return true;
		}

		return board[0][2].equals(symbol)
				&& board[1][1].equals(symbol)
				&& board[2][0].equals(symbol);
	}

	private boolean isBoardFull() {

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {

				if (board[row][col].isEmpty()) {
					return false;
				}
			}
		}

		return true;
	}

	private void clearBoard() {

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				board[row][col] = "";
			}
		}
	}

	private void broadcastGameState(String type, String status) {

		for (ConnectionToClient player : players) {

			GameMessage message = new GameMessage(type);

			message.setSymbol(player == playerX ? "X" : "O");

			String[][] boardCopy = new String[3][3];

			for (int i = 0; i < 3; i++) {
				boardCopy[i] = board[i].clone();
			}

			message.setBoard(boardCopy);
			message.setCurrentTurn(currentTurn);
			message.setStatus(status);

			sendMessage(player, message);
		}
	}

	private void sendStatus(ConnectionToClient client, String status) {

		GameMessage message = new GameMessage("STATUS");

		message.setStatus(status);

		sendMessage(client, message);
	}

	private void sendMessage(
			ConnectionToClient client, GameMessage message) {

		try {
			client.sendToClient(message);
		} catch (IOException e) {
			System.out.println("Failed to send message: " + e.getMessage());
		}
	}

	@Override
	protected synchronized void clientDisconnected(ConnectionToClient client) {
		removePlayer(client);
	}

	@Override
	protected synchronized void clientException(
			ConnectionToClient client, Throwable exception) {
		removePlayer(client);
	}

	private void removePlayer(ConnectionToClient client) {

		if (!players.remove(client)) {
			return;
		}

		gameActive = false;

		playerX = null;
		playerO = null;

		clearBoard();

		System.out.println("Player disconnected.");

		for (ConnectionToClient player : players) {
			sendStatus(player,
					"Opponent disconnected. Waiting for another player...");
		}
	}
}

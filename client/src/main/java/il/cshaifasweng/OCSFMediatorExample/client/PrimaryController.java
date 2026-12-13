
package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.GameMessage;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;

public class PrimaryController {

	private final TextField hostField = new TextField("localhost");
	private final TextField portField = new TextField("3000");

	private final Button connectButton = new Button("Connect");

	private final Label statusLabel =
			new Label("Connect to start playing");

	private final Label playerLabel =
			new Label("Not connected");

	private final Button[][] cells = new Button[3][3];

	private SimpleClient client;

	private String mySymbol = "";

	private boolean myTurn = false;

	public Parent createView() {

		VBox root = new VBox(18);
		root.setAlignment(Pos.CENTER);
		root.setPadding(new Insets(25));

		root.setStyle(
				"-fx-background-color: #f1f5f9;" +
						"-fx-font-family: Arial;"
		);

		Label title = new Label("TIC-TAC-TOE");

		title.setStyle(
				"-fx-font-size: 32px;" +
						"-fx-font-weight: bold;" +
						"-fx-text-fill: #1e293b;"
		);

		Label subtitle = new Label("Multiplayer Game");

		subtitle.setStyle(
				"-fx-font-size: 15px;" +
						"-fx-text-fill: #64748b;"
		);

		hostField.setPromptText("Server IP");
		hostField.setPrefWidth(170);

		portField.setPromptText("Port");
		portField.setPrefWidth(75);

		connectButton.setStyle(
				"-fx-background-color: #2563eb;" +
						"-fx-text-fill: white;" +
						"-fx-font-weight: bold;" +
						"-fx-padding: 8 15;"
		);

		connectButton.setOnAction(e -> connect());

		HBox connectionBox = new HBox(
				8, hostField, portField, connectButton
		);

		connectionBox.setAlignment(Pos.CENTER);

		playerLabel.setStyle(
				"-fx-font-size: 20px;" +
						"-fx-font-weight: bold;"
		);

		statusLabel.setWrapText(true);
		statusLabel.setMaxWidth(400);
		statusLabel.setAlignment(Pos.CENTER);

		statusLabel.setStyle(
				"-fx-font-size: 16px;" +
						"-fx-text-fill: #475569;"
		);

		GridPane board = new GridPane();

		board.setAlignment(Pos.CENTER);
		board.setHgap(8);
		board.setVgap(8);

		for (int row = 0; row < 3; row++) {

			for (int col = 0; col < 3; col++) {

				Button cell = new Button("");

				cell.setMinSize(105, 105);
				cell.setPrefSize(105, 105);
				cell.setDisable(true);

				cell.setStyle(cellStyle(""));

				final int r = row;
				final int c = col;

				cell.setOnAction(e -> makeMove(r, c));

				cells[row][col] = cell;

				board.add(cell, col, row);
			}
		}

		Label footer = new Label(
				"OCSF | JavaFX | EventBus"
		);

		footer.setStyle("-fx-text-fill: #64748b;");

		root.getChildren().addAll(
				title,
				subtitle,
				connectionBox,
				new Separator(),
				playerLabel,
				statusLabel,
				board,
				footer
		);

		EventBus.getDefault().register(this);

		return root;
	}

	// Connection runs in a background thread
	private void connect() {

		String host = hostField.getText().trim();

		final int port;

		try {

			port = Integer.parseInt(
					portField.getText().trim()
			);

		} catch (NumberFormatException e) {

			statusLabel.setText("Invalid port number.");
			return;
		}

		if (host.isEmpty() || port < 1 || port > 65535) {

			statusLabel.setText("Invalid host or port.");
			return;
		}

		client = SimpleClient.getClient(host, port);

		SimpleClient connectingClient = client;

		connectButton.setDisable(true);
		hostField.setDisable(true);
		portField.setDisable(true);

		statusLabel.setText("Connecting to server...");

		Thread connectionThread = new Thread(() -> {

			try {

				connectingClient.openConnection();

				Platform.runLater(() -> {

					playerLabel.setText("Connected");

					statusLabel.setText(
							"Waiting for another player..."
					);

				});

			} catch (IOException e) {

				Platform.runLater(() -> {

					statusLabel.setText(
							"Connection failed: " + e.getMessage()
					);

					connectButton.setDisable(false);
					hostField.setDisable(false);
					portField.setDisable(false);

				});
			}

		}, "Server-Connection-Thread");

		connectionThread.setDaemon(true);
		connectionThread.start();
	}

	private void makeMove(int row, int col) {

		if (!myTurn || client == null) {
			return;
		}

		try {

			myTurn = false;
			disableBoard();

			client.sendMove(row, col);

		} catch (IOException e) {

			statusLabel.setText("Failed to send move.");

			myTurn = true;
			refreshButtons();
		}
	}

	@Subscribe
	public void onGameMessage(GameMessage message) {

		Platform.runLater(() -> updateGame(message));
	}

	private void updateGame(GameMessage message) {

		String type = message.getType();

		switch (type) {

			case "START":
			case "UPDATE":
			case "END":

				mySymbol = message.getSymbol();

				playerLabel.setText("You are " + mySymbol);

				playerLabel.setStyle(
						"-fx-font-size: 20px;" +
								"-fx-font-weight: bold;" +
								"-fx-text-fill: " +
								("X".equals(mySymbol)
										? "#2563eb;" : "#dc2626;")
				);

				updateBoard(message.getBoard());

				if ("END".equals(type)) {

					myTurn = false;

					if ("Draw!".equals(message.getStatus())) {

						statusLabel.setText("Draw!");

					} else if (
							(mySymbol + " wins!")
									.equals(message.getStatus())
					) {

						statusLabel.setText("You win!");

					} else {

						statusLabel.setText("You lose!");
					}

				} else {

					myTurn = mySymbol.equals(
							message.getCurrentTurn()
					);

					statusLabel.setText(
							myTurn
									? "Your turn!"
									: "Opponent's turn..."
					);
				}

				refreshButtons();

				break;

			case "STATUS":

				statusLabel.setText(message.getStatus());

				if (message.getStatus() != null &&
						(message.getStatus().contains("Waiting")
								|| message.getStatus().contains("full"))) {

					myTurn = false;
					disableBoard();
				}

				if (message.getStatus() != null &&
						message.getStatus().contains("disconnected")) {

					playerLabel.setText("Waiting for opponent");
					clearBoard();
				}

				break;

			case "DISCONNECTED":

				myTurn = false;
				disableBoard();

				statusLabel.setText(message.getStatus());
				playerLabel.setText("Not connected");

				connectButton.setDisable(false);
				hostField.setDisable(false);
				portField.setDisable(false);

				break;

			default:
				break;
		}
	}

	private void updateBoard(String[][] board) {

		if (board == null) {
			return;
		}

		for (int row = 0; row < 3; row++) {

			for (int col = 0; col < 3; col++) {

				String value = board[row][col];

				if (value == null) {
					value = "";
				}

				cells[row][col].setText(value);
				cells[row][col].setStyle(cellStyle(value));
			}
		}
	}

	private String cellStyle(String value) {

		String color = "X".equals(value)
				? "#2563eb"
				: "#dc2626";

		return "-fx-background-color: white;" +
				"-fx-background-radius: 10;" +
				"-fx-border-color: #cbd5e1;" +
				"-fx-border-radius: 10;" +
				"-fx-font-size: 44px;" +
				"-fx-font-weight: bold;" +
				"-fx-text-fill: " + color + ";" +
				"-fx-opacity: 1;";
	}

	private void refreshButtons() {

		for (int row = 0; row < 3; row++) {

			for (int col = 0; col < 3; col++) {

				cells[row][col].setDisable(
						!myTurn ||
								!cells[row][col].getText().isEmpty()
				);
			}
		}
	}

	private void disableBoard() {

		for (Button[] row : cells) {

			for (Button cell : row) {

				cell.setDisable(true);
			}
		}
	}

	private void clearBoard() {

		for (Button[] row : cells) {

			for (Button cell : row) {

				cell.setText("");
				cell.setStyle(cellStyle(""));
				cell.setDisable(true);
			}
		}
	}

	public void dispose() {

		EventBus.getDefault().unregister(this);
	}
}

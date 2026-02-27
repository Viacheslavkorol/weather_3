package org.example.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class GraphController {

    private static final String API_KEY = "1402ba6c75b5ac1de57a0fad2921f49c";

    @FXML
    private ComboBox<String> chartTypeSelector;
    @FXML
    private LineChart<String, Number> weatherChart;
    @FXML
    private CategoryAxis xAxis;
    @FXML
    private NumberAxis yAxis;

    @FXML
    public void initialize() {
        chartTypeSelector.getItems().addAll("Температура (°C)", "Опади (мм)", "Вітер (м/с)");
        chartTypeSelector.getSelectionModel().select(0);
        chartTypeSelector.setOnAction(event -> fetchDataAndPlot());
        fetchDataAndPlot();
    }

    private void fetchDataAndPlot() {

        String city = HelloController.currentCity;

        new Thread(() -> {
            try {
                String url = "https://api.openweathermap.org/data/2.5/forecast?q=" + city + "&appid=" + API_KEY + "&units=metric&lang=ua";
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    plotChart(response.body());
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void plotChart(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            JsonNode list = root.get("list");

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            String type = chartTypeSelector.getValue();
            series.setName(type);

            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
            int pointsToShow = 8;

            for (int i = 0; i < pointsToShow; i++) {
                JsonNode item = list.get(i);
                long dt = item.get("dt").asLong();
                String timeLabel = timeFormatter.format(Instant.ofEpochSecond(dt));
                double value = 0;

                if (type.contains("Температура")) {
                    value = item.get("main").get("temp").asDouble();
                } else if (type.contains("Вітер")) {
                    value = item.get("wind").get("speed").asDouble();
                } else if (type.contains("Опади")) {
                    if (item.has("rain") && item.get("rain").has("3h")) {
                        value = item.get("rain").get("3h").asDouble();
                    } else if (item.has("snow") && item.get("snow").has("3h")) {
                        value = item.get("snow").get("3h").asDouble();
                    }
                }
                series.getData().add(new XYChart.Data<>(timeLabel, value));
            }

            Platform.runLater(() -> {
                weatherChart.getData().clear();
                weatherChart.getData().add(series);
                if (type.contains("Температура")) yAxis.setLabel("Градуси");
                else if (type.contains("Вітер")) yAxis.setLabel("м/с");
                else yAxis.setLabel("мм");
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void goBack() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("hello-view.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 900, 600);
            Stage stage = (Stage) chartTypeSelector.getScene().getWindow();
            stage.setScene(scene);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
 }
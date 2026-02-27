package org.example.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class HelloController {

    private static final String API_KEY = "1402ba6c75b5ac1de57a0fad2921f49c";


    public static String currentCity = "Kyiv";

    @FXML
    private TextField txtCity;
    @FXML
    private Label lblTemperature, lblCondition, lblLocation, lblHumidity, lblWind;
    @FXML
    private Label lblDate;
    @FXML
    private ToggleButton btnTheme;
    @FXML
    private VBox rootContainer;
    @FXML
    private WebView mapView;

    @FXML
    private StackPane mainIconContainer;
    @FXML
    private StackPane iconHour1, iconHour2, iconHour3, iconHour4;
    @FXML
    private StackPane iconDay1, iconDay2, iconDay3;

    @FXML
    private Label hour1Time, hour1Temp, hour2Time, hour2Temp, hour3Time, hour3Temp, hour4Time, hour4Temp;
    @FXML
    private Label day1Name, day1Temp, day2Name, day2Temp, day3Name, day3Temp;

    private final Map<String, Image> imageCache = new HashMap<>();

    @FXML
    public void initialize() {
        mapView.setPageFill(Color.TRANSPARENT);
        mapView.setContextMenuEnabled(false);
        useLocation();
        txtCity.setOnAction(event -> searchWeather());
    }

    @FXML
    private void openGraphWindow() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("graph-view.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 900, 600);
            Stage stage = (Stage) txtCity.getScene().getWindow();
            stage.setScene(scene);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void useLocation() {
        new Thread(() -> {
            try {
                String url = "http://ip-api.com/json/";
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode root = mapper.readTree(response.body());
                    String city = root.get("city").asText();

                    Platform.runLater(() -> {
                        txtCity.setText(city);
                        fetchWeatherData(city);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> fetchWeatherData("Kyiv"));
            }
        }).start();
    }

    @FXML
    private void toggleTheme() {
        if (btnTheme.isSelected()) {
            rootContainer.getStyleClass().add("dark-mode");
            btnTheme.setText("Світла тема");
            mapView.setOpacity(0.8);
        } else {
            rootContainer.getStyleClass().remove("dark-mode");
            btnTheme.setText("Темна тема");
            mapView.setOpacity(1.0);
        }
    }

    @FXML
    private void searchWeather() {
        String city = txtCity.getText().trim();
        if (!city.isEmpty()) fetchWeatherData(city);
    }

    private void fetchWeatherData(String cityName) {
        currentCity = cityName;
        fetchCurrentWeather(cityName);
        fetchForecast(cityName);
    }

    private void fetchCurrentWeather(String cityName) {
        new Thread(() -> {
            try {
                String url = "https://api.openweathermap.org/data/2.5/weather?q=" + cityName + "&appid=" + API_KEY + "&units=metric&lang=ua";
                sendRequest(url, true);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void fetchForecast(String cityName) {
        new Thread(() -> {
            try {
                String url = "https://api.openweathermap.org/data/2.5/forecast?q=" + cityName + "&appid=" + API_KEY + "&units=metric&lang=ua";
                sendRequest(url, false);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void sendRequest(String url, boolean isCurrent) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 200) {
            if (isCurrent) parseCurrentWeather(response.body());
            else parseForecast(response.body());
        }
    }

    private void parseCurrentWeather(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);

            String city = root.get("name").asText();
            currentCity = city;
            double temp = root.get("main").get("temp").asDouble();
            long dt = root.get("dt").asLong();

            JsonNode weatherNode = root.get("weather").get(0);
            String description = weatherNode.get("description").asText();
            String mainCondition = weatherNode.get("main").asText();
            String iconCode = weatherNode.get("icon").asText();

            int humidity = root.get("main").get("humidity").asInt();
            double wind = root.get("wind").get("speed").asDouble();

            double lat = root.get("coord").get("lat").asDouble();
            double lon = root.get("coord").get("lon").asDouble();

            String finalDesc = description.substring(0, 1).toUpperCase() + description.substring(1);

            Locale ukLocale = new Locale("uk", "UA");
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("cccc, d MMMM", ukLocale).withZone(ZoneId.systemDefault());
            String dateText = dateFormatter.format(Instant.ofEpochSecond(dt));
            dateText = dateText.substring(0, 1).toUpperCase() + dateText.substring(1);
            String finalDate = dateText;

            Platform.runLater(() -> {
                lblLocation.setText(city);
                if (lblDate != null) lblDate.setText(finalDate);
                lblTemperature.setText(Math.round(temp) + "°");
                lblCondition.setText(finalDesc);
                if (lblHumidity != null) lblHumidity.setText("Вологість: " + humidity + "%");
                if (lblWind != null) lblWind.setText("Вітер: " + wind + " м/с");

                setWeatherIcon(mainIconContainer, mainCondition, iconCode, 100);
                updateBackground(mainCondition, iconCode);

                loadMap(lat, lon);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadMap(double lat, double lon) {
        WebEngine webEngine = mapView.getEngine();

        String htmlContent = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="utf-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                    <style>
                        body { margin: 0; padding: 0; background: transparent; }
                        #map { height: 100vh; width: 100%; }
                    </style>
                </head>
                <body>
                    <div id="map"></div>
                    <script>
                        var map = L.map('map', {
                            zoomControl: false, 
                            attributionControl: false
                        }).setView([LAT, LON], 13);
                
                        L.tileLayer('https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png', {
                            maxZoom: 20,
                            subdomains: 'abcd'
                        }).addTo(map);
                
                        var icon = L.icon({
                            iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
                            shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
                            iconSize: [25, 41],
                            iconAnchor: [12, 41]
                        });
                
                        L.marker([LAT, LON], {icon: icon}).addTo(map);
                    </script>
                </body>
                </html>
                """
                .replace("LAT", String.valueOf(lat))
                .replace("LON", String.valueOf(lon));

        webEngine.loadContent(htmlContent);
    }

    private void parseForecast(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            JsonNode list = root.get("list");

            Locale ukLocale = new Locale("uk", "UA");
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
            DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("cccc, d MMM", ukLocale).withZone(ZoneId.systemDefault());

            Platform.runLater(() -> {
                setForecastItem(hour1Time, hour1Temp, iconHour1, list.get(0), timeFormatter, false);
                setForecastItem(hour2Time, hour2Temp, iconHour2, list.get(1), timeFormatter, false);
                setForecastItem(hour3Time, hour3Temp, iconHour3, list.get(2), timeFormatter, false);
                setForecastItem(hour4Time, hour4Temp, iconHour4, list.get(3), timeFormatter, false);

                setForecastItem(day1Name, day1Temp, iconDay1, list.get(8), dayFormatter, true);
                setForecastItem(day2Name, day2Temp, iconDay2, list.get(16), dayFormatter, true);
                setForecastItem(day3Name, day3Temp, iconDay3, list.get(24), dayFormatter, true);
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setForecastItem(Label titleLbl, Label tempLbl, StackPane iconBox, JsonNode node, DateTimeFormatter formatter, boolean isDayName) {
        if (node != null) {
            long dt = node.get("dt").asLong();
            double temp = node.get("main").get("temp").asDouble();

            JsonNode weatherNode = node.get("weather").get(0);
            String mainCondition = weatherNode.get("main").asText();
            String iconCode = weatherNode.get("icon").asText();

            String titleText = formatter.format(Instant.ofEpochSecond(dt));
            if (isDayName) {
                titleText = titleText.substring(0, 1).toUpperCase() + titleText.substring(1);
            }

            titleLbl.setText(titleText);
            tempLbl.setText(Math.round(temp) + "°");
            setWeatherIcon(iconBox, mainCondition, iconCode, 35);
        }
    }

    private void updateBackground(String condition, String iconCode) {
        boolean isNight = iconCode.endsWith("n");
        String style;
        if (isNight) {
            style = "-fx-background-color: linear-gradient(to bottom, #0f2027, #203a43, #2c5364);";
        } else if (condition.contains("Rain") || condition.contains("Drizzle") || condition.contains("Thunder")) {
            style = "-fx-background-color: linear-gradient(to bottom, #373B44, #4286f4);";
        } else if (condition.contains("Snow")) {
            style = "-fx-background-color: linear-gradient(to bottom, #83a4d4, #b6fbff);";
        } else if (condition.contains("Clear") || condition.contains("Sun")) {
            style = "-fx-background-color: linear-gradient(to bottom, #2980B9, #6DD5FA, #FFF4E0);";
        } else if (condition.contains("Clouds")) {
            style = "-fx-background-color: linear-gradient(to bottom, #89CFF0, #A8E0FF);";
        } else {
            style = "-fx-background-color: linear-gradient(to bottom, #D6EAF8, #F0F8FF);";
        }

        if (rootContainer != null) rootContainer.setStyle(style);
    }

    private void setWeatherIcon(StackPane container, String condition, String iconCode, double size) {
        container.getChildren().clear();
        String imageName;
        boolean isNight = iconCode.endsWith("n");

        if (condition.contains("Rain") || condition.contains("Drizzle") || condition.contains("Thunder")) {
            imageName = "rain.gif";
        } else if (condition.contains("Snow")) {
            imageName = "snow.gif";
        } else if (condition.contains("Fog") || condition.contains("Mist") || condition.contains("Haze")) {
            imageName = "fog.gif";
        } else if (condition.contains("Clear") || condition.contains("Sun")) {
            imageName = isNight ? "moon.gif" : "sun.gif";
        } else {
            imageName = "cloud.gif";
        }

        try {
            Image gif = imageCache.get(imageName);
            if (gif == null) {
                if (imageName.equals("moon.gif") && getClass().getResourceAsStream("/org/example/demo/images/moon.gif") == null)
                    imageName = "sun.gif";
                if (imageName.equals("fog.gif") && getClass().getResourceAsStream("/org/example/demo/images/fog.gif") == null)
                    imageName = "cloud.gif";

                gif = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/org/example/demo/images/" + imageName)));
                imageCache.put(imageName, gif);
            }

            ImageView view = new ImageView(gif);
            view.setFitHeight(size);
            view.setFitWidth(size);
            view.setPreserveRatio(true);
            container.getChildren().add(view);
        } catch (Exception e) {
        }
    }
}
package tn.esprit.utils;

import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Callback;

import java.io.File;

/**
 * Reusable image cell factory.
 * Resolves images from Symfony uploads folder or local path.
 * Usage in any controller:
 *
 *   colImage.setCellValueFactory(new PropertyValueFactory<>("imagePath"));
 *   colImage.setCellFactory(ImageCellFactory.create(60, 50));
 */
public class ImageCellFactory {

    // ── Symfony uploads path — update this to match your project location ──
    private static final String SYMFONY_UPLOADS_PATH =
            "C:\\Users\\YatoSama\\Desktop\\projet Pi\\TestClone\\public\\uploads\\guides\\";

    /**
     * Resolves image file from Symfony uploads folder or local full path.
     */
    private static File resolveFile(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;

        // 1. Try Symfony uploads folder (just filename stored in DB)
        File symfonyFile = new File(SYMFONY_UPLOADS_PATH + imagePath);
        if (symfonyFile.exists()) return symfonyFile;

        // 2. Try as full local path (newly selected image not yet saved)
        File localFile = new File(imagePath);
        if (localFile.exists()) return localFile;

        return null;
    }

    /**
     * @param fitWidth  thumbnail width in pixels
     * @param fitHeight thumbnail height in pixels
     */
    public static <T> Callback<TableColumn<T, String>, TableCell<T, String>> create(
            double fitWidth, double fitHeight) {

        return column -> new TableCell<T, String>() {

            private final ImageView imageView = new ImageView();

            {
                imageView.setFitWidth(fitWidth);
                imageView.setFitHeight(fitHeight);
                imageView.setPreserveRatio(true);
                imageView.setSmooth(true);
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(String imagePath, boolean empty) {
                super.updateItem(imagePath, empty);

                if (empty || imagePath == null || imagePath.trim().isEmpty()) {
                    setGraphic(null);
                    setText("No photo");
                    setStyle("-fx-text-fill: #bbb; -fx-font-size: 10;");
                } else {
                    File file = resolveFile(imagePath);
                    if (file != null) {
                        try {
                            imageView.setImage(new Image(file.toURI().toString(),
                                    fitWidth, fitHeight, true, true, false));
                            setGraphic(imageView);
                            setText(null);
                            setStyle("");
                        } catch (Exception e) {
                            setGraphic(null);
                            setText("Error");
                            setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 10;");
                        }
                    } else {
                        setGraphic(null);
                        setText("Not found");
                        setStyle("-fx-text-fill: #e74c3c; -fx-font-size: 10;");
                    }
                }
            }
        };
    }
}
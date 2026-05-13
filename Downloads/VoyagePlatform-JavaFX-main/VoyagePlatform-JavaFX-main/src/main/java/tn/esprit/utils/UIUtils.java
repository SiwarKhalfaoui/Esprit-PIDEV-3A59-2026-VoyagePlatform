package tn.esprit.utils;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;

public class UIUtils {

    /**
     * Loads an image into an ImageView with a circular clip and aspect-fill centering.
     * @param iv The ImageView to populate.
     * @param image The Image to load.
     */
    public static void setCircularImage(ImageView iv, Image image) {
        if (image == null || iv == null) return;

        double width = image.getWidth();
        double height = image.getHeight();
        
        // 1. Center-crop to square
        double minSide = Math.min(width, height);
        double x = (width - minSide) / 2;
        double y = (height - minSide) / 2;
        
        iv.setViewport(new Rectangle2D(x, y, minSide, minSide));
        iv.setImage(image);
        
        // 2. Apply circular clip based on ImageView fit size
        double size = iv.getFitWidth() > 0 ? iv.getFitWidth() : 100;
        Circle clip = new Circle(size / 2, size / 2, size / 2);
        iv.setClip(clip);
    }
}

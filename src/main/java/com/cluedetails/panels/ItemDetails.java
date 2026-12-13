package com.cluedetails.panels;

import lombok.AccessLevel;
import lombok.Getter;
import net.runelite.client.util.AsyncBufferedImage;

import javax.swing.*;
import java.util.function.IntFunction;

@Getter
public class ItemDetails
{
    private final int id;
    private final String name;
    @Getter(AccessLevel.NONE)
    private final IntFunction<AsyncBufferedImage> imageLoader;
    @Getter(AccessLevel.NONE)
    private ImageIcon icon;

    public ItemDetails(int id, String name, IntFunction<AsyncBufferedImage> imageLoader)
    {
        this.id = id;
        this.name = name;
        this.imageLoader = imageLoader;
    }

    // Loaded on first use, so only items that are actually shown get an image. Swing thread only.
    // onLoaded is only registered when the icon is first created, as it would otherwise run again on every repaint
    public ImageIcon getIcon(Runnable onLoaded)
    {
        if (icon == null)
        {
            AsyncBufferedImage image = imageLoader.apply(id);
            icon = new ImageIcon(image);
            image.onLoaded(onLoaded);
        }
        return icon;
    }
}

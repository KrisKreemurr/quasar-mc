package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;

public interface IFontExtension {
   FormattedText ELLIPSIS = FormattedText.of("...");

   private Font self() {
      return (Font)this;
   }

   default FormattedText ellipsize(FormattedText text, int maxWidth) {
      Font self = this.self();
      int strWidth = self.width(text);
      int ellipsisWidth = self.width(ELLIPSIS);
      if (strWidth > maxWidth) {
         return ellipsisWidth >= maxWidth
            ? self.substrByWidth(text, maxWidth)
            : FormattedText.composite(new FormattedText[]{self.substrByWidth(text, maxWidth - ellipsisWidth), ELLIPSIS});
      } else {
         return text;
      }
   }
}

JButton addTextBtn = ModernComponentFactory.createPrimaryButton("Add Text");
addTextBtn.addActionListener(new ActionListener() {
  public void actionPerformed(ActionEvent e) {
    final BufferedImage mimg = renderPanel.getBufferedImage();
    if (mimg == null) {
      System.out.println("No image to add text to!");
      return;
    }

    try {
      int x = Integer.parseInt(textXField.getText().trim());
      int y = Integer.parseInt(textYField.getText().trim());
      String text = textContentField.getText();
      String family = (String) fontFamilyCombo.getSelectedItem();
      int size = Integer.parseInt(fontSizeField.getText().trim());
      double rotationDegrees = Double.parseDouble(rotationField.getText().trim());

      String styleSel = (String) fontStyleCombo.getSelectedItem();
      int style;
      if (styleSel.equals("Bold")) style = Font.BOLD;
      else if (styleSel.equals("Italic")) style = Font.ITALIC;
      else if (styleSel.equals("Bold Italic")) style = Font.BOLD | Font.ITALIC;
      else style = Font.PLAIN;

      Font font = new Font(family, style, size);
      Color color = selectedTextColor[0];

      BufferedImage currentImage = renderPanel.getBufferedImage();
      BufferedImage workingCopy = new BufferedImage(
      currentImage.getWidth(),
      currentImage.getHeight(),
      currentImage.getType()
      );
      Graphics2D g2d = workingCopy.createGraphics();
      g2d.drawImage(currentImage, 0, 0, null);
      g2d.dispose();

      TextAddInfo tinfo = new TextAddInfo(font, color, rotationDegrees, text, x, y);
      tinfo.setOriginalImage(currentImage);
      tinfo.drawText(workingCopy);
      renderPanel.setBufferedImage(workingCopy);
      renderPanel.repaint();
      Utilities.textInfos.add(tinfo);

    } catch (Exception exc) {
      exc.printStackTrace();
    }
  }
});

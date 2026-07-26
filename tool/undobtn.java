JButton undoTextBtn = ModernComponentFactory.createPrimaryButton("Undo Last Text");
undoTextBtn.addActionListener(new ActionListener() {
  public void actionPerformed(ActionEvent e) {
	  
    int tsize = Utilities.textInfos.size();

    if (tsize < 1) {
      System.out.println("Nothing to undo!");
      return;
    }

    Utilities.textInfos.remove(tsize - 1);

    tsize = Utilities.textInfos.size();
    if (tsize < 1) {
      System.out.println("All text removed. Please re-render the scene.");
      return;
      }

      TextAddInfo tai = Utilities.textInfos.get(tsize - 1);
      BufferedImage previous = tai.getBufferedImage();

      if (previous != null) {
      renderPanel.setBufferedImage(previous);
      renderPanel.repaint();
      } else {
      System.out.println("Unable to restore previous state!");
      }
      
      }
      });

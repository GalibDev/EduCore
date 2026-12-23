import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Lossless PNG input; creates resized PNG/ICO assets without changing the supplied artwork. */
public class PrepareIcon {
  public static void main(String[] args) throws Exception {
    BufferedImage source=ImageIO.read(Path.of(args[0]).toFile());if(source==null)throw new IOException("Invalid icon source");
    int[] sizes={16,24,32,48,64,128,256};java.util.List<byte[]> frames=new ArrayList<>();
    for(int size:sizes){BufferedImage image=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);g.drawImage(source,0,0,size,size,null);g.dispose();ByteArrayOutputStream encoded=new ByteArrayOutputStream();ImageIO.write(image,"png",encoded);frames.add(encoded.toByteArray());if(size==256)ImageIO.write(image,"png",Path.of(args[2]).toFile());}
    int offset=6+16*sizes.length,total=offset+frames.stream().mapToInt(a->a.length).sum();ByteBuffer ico=ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);ico.putShort((short)0).putShort((short)1).putShort((short)sizes.length);
    for(int i=0;i<sizes.length;i++){ico.put((byte)(sizes[i]==256?0:sizes[i])).put((byte)(sizes[i]==256?0:sizes[i])).put((byte)0).put((byte)0).putShort((short)1).putShort((short)32).putInt(frames.get(i).length).putInt(offset);offset+=frames.get(i).length;}
    for(byte[] frame:frames)ico.put(frame);Files.write(Path.of(args[1]),ico.array());System.out.println("Created 7-size Windows ICO and application PNG from supplied EduCore artwork.");
  }
}

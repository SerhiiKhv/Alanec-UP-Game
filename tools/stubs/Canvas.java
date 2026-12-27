package android.graphics; public class Canvas{java.awt.Graphics2D g;java.util.Stack<java.awt.Graphics2D> stack=new java.util.Stack<>();
public Canvas(java.awt.Graphics2D v){g=v;g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,java.awt.RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);}
public int save(){stack.push(g);g=(java.awt.Graphics2D)g.create();return stack.size();}public void restore(){g.dispose();g=stack.pop();}public void restoreToCount(int q){while(stack.size()>=q)restore();}
public void translate(float x,float y){g.translate(x,y);}public void scale(float x,float y){g.scale(x,y);}public void rotate(float d){g.rotate(Math.toRadians(d));}
public void clipRect(float a,float b,float c,float d){g.clip(new java.awt.geom.Rectangle2D.Float(a,b,c-a,d-b));}
void draw(java.awt.Shape f,Paint p){
g.setComposite(java.awt.AlphaComposite.SrcOver);g.setColor(p.color);if(p.shader!=null){g.setPaint(p.shader.fx);g.setComposite(java.awt.AlphaComposite.SrcOver.derive(p.color.getAlpha()/255f));}
if(p.style==Paint.Style.STROKE){g.setStroke(new java.awt.BasicStroke(p.width));g.draw(f);}else g.fill(f);}
public void drawPath(Path f,Paint p){draw(f.f,p);}
public void drawCircle(float x,float y,float r,Paint p){drawOval(x-r,y-r,x+r,y+r,p);}
public void drawOval(float a,float b,float c,float d,Paint p){draw(new java.awt.geom.Ellipse2D.Float(a,b,c-a,d-b),p);}
public void drawLine(float a,float b,float c,float d,Paint p){draw(new java.awt.geom.Line2D.Float(a,b,c,d),p);}
public void drawArc(float a,float b,float c,float d,float start,float end,boolean use,Paint p){draw(new java.awt.geom.Arc2D.Float(a,b,c-a,d-b,-start,-end,0),p);}
public void drawRoundRect(float a,float b,float c,float d,float x,float y,Paint p){draw(new java.awt.geom.RoundRectangle2D.Float(a,b,c-a,d-b,x*2,y*2),p);}
public void drawText(String s,float x,float y,Paint p){g.setComposite(java.awt.AlphaComposite.SrcOver);g.setColor(p.color);g.setFont(new java.awt.Font("SansSerif",1,(int)p.sz));g.drawString(s,x-g.getFontMetrics().stringWidth(s)*.5f,y);}
public void drawBitmap(Bitmap b,Rect s,RectF d,Paint p){g.setComposite(java.awt.AlphaComposite.SrcOver.derive(p.alpha));g.drawImage(b.image,(int)d.a,(int)d.b,(int)d.c,(int)d.d,s.a,s.b,s.c,s.d,null);}}
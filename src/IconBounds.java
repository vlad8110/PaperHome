package dev.vlad.paperhome;

/** Exclusive right/bottom bounds of a monochrome glyph, ignoring faint shadows. */
record IconBounds(int left,int top,int right,int bottom) {
    static IconBounds find(int[] pixels,int size) {
        int l=size,t=size,r=-1,b=-1;
        for(int y=0;y<size;y++) {
            for(int x=0;x<size;x++) {
                if((pixels[y*size+x]>>>24)<32)continue;
                l=Math.min(l,x);
                t=Math.min(t,y);
                r=Math.max(r,x);
                b=y;
            }
        }
        return r<0?null:new IconBounds(l,t,r+1,b+1);
    }
}

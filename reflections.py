"""Depth-rasterise robot views from the game's own mesh for mobile wall reflections."""
from PIL import Image
import numpy as np
import math

def bake(parts,colors,team,out):
    size=320
    atlas=Image.new('RGBA',(4*size,4*size))
    xyz=np.array([v[:3] for rows in parts.values() for v in rows]).reshape(-1,3,3)
    normals=np.array([v[3:6] for rows in parts.values() for v in rows[::3]])
    labels=np.array([m for m,rows in parts.items() for v in rows[::3]])
    base=np.array([list(bytes.fromhex(colors[m][0])) for m in labels])
    for i in range(16):
        a=i*math.tau/16
        u,v=math.cos(a),math.sin(a)
        nx,ny,nz=normals.T
        facing=nx*u+nz*v
        brightness=.62+.38*ny+.17*facing+.17*(nz*u-nx*v)
        brightness+=.33*((labels=='white')|(labels==team))
        brightness=np.where(labels=='rim',.54+.52*np.sin(ny*10)**2,brightness)
        color=np.uint8(np.clip(base*brightness[:,None],0,255))
        pixels=np.zeros((size,size,4),dtype=np.uint8)
        depth=np.full((size,size),-np.inf)
        x,y,z=xyz.transpose(2,0,1)
        screenX=size*(.5+(z*u-x*v)/.48)
        screenY=size*(1-y/.86)
        screenZ=x*u+z*v
        for k in np.flatnonzero(facing>1e-5):
            ax,bx,cx=screenX[k];ay,by,cy=screenY[k]
            denom=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy)
            if abs(denom)<1.e-6:continue
            region=np.s_[max(0,int(min(ay,by,cy))):1+int(max(ay,by,cy)),
                         max(0,int(min(ax,bx,cx))):1+int(max(ax,bx,cx))]
            yy,xx=np.ogrid[region]
            xx=xx+.5-cx;yy=yy+.5-cy
            l=((by-cy)*xx+(cx-bx)*yy)/denom
            r=((cy-ay)*xx+(ax-cx)*yy)/denom
            t=1-l-r
            dist=l*screenZ[k,0]+r*screenZ[k,1]+t*screenZ[k,2]
            mask=(l>=0)&(r>=0)&(t>=0)&(dist>depth[region])
            depth[region][mask]=dist[mask]
            pixels[region][mask,:3]=color[k]
            pixels[region][mask,3]=255
        atlas.paste(Image.fromarray(pixels),(i%4*size,i//4*size))
    atlas.resize((512,512),Image.Resampling.LANCZOS).save(out/(team+'-views.png'))

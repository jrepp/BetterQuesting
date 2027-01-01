package bq_standard;

import betterquesting.compat.mc.Block;
import betterquesting.compat.mc.Blocks;
import betterquesting.compat.nbt.NBTTagCompound;

public class NbtBlockType // TODO: Make a version of this for the base mod and give it a dedicated editor
{
    public Block b = Blocks.LOG;
    public int m = -1;
    public int n = 1;
    public String oreDict = "";
    public NBTTagCompound tags = new NBTTagCompound();
    
    public NbtBlockType()
    {
    }
    
    public NbtBlockType(Block block)
    {
        this.b = block;
        this.oreDict = "";
        this.tags = new NBTTagCompound();
    }
    
    public NBTTagCompound writeToNBT(NBTTagCompound json)
    {
        json.setString("blockID", b.getRegistryName());
        json.setInteger("meta", m);
        json.setTag("nbt", tags);
        json.setInteger("amount", n);
        json.setString("oreDict", oreDict);
        return json;
    }
    
    public void readFromNBT(NBTTagCompound json)
    {
        b = new Block(json.getString("blockID"));
        m = json.getInteger("meta");
        tags = json.getCompoundTag("nbt");
        n = json.getInteger("amount");
        oreDict = json.getString("oreDict");
    }
    
}

package betterquesting.api2.client.gui.resources.textures;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.gui.QuestGui;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;

import java.util.*;

public class OreDictTexture extends SlideShowTexture
{
    public OreDictTexture(float interval, BigItemStack stack, boolean showCount, boolean keepAspect)
    {
        super(interval, splitOreTextures(stack, showCount, keepAspect).toArray(new ItemTexture[0]));
    }
    
    public OreDictTexture(float interval, Collection<BigItemStack> list, boolean showCount, boolean keepAspect)
    {
        super(interval, buildTextures(list, showCount, keepAspect).toArray(new ItemTexture[0]));
    }
    
    private static List<ItemTexture> buildTextures(Collection<BigItemStack> subItems, boolean showCount, boolean keepAspect)
    {
        List<ItemTexture> list = new ArrayList<>();
        subItems.forEach((is) -> list.add(new ItemTexture(is, showCount, keepAspect)));
        return list;
    }
    
    private static List<ItemTexture> splitOreTextures(BigItemStack stack, boolean showCount, boolean keepAspect)
    {
        List<ItemTexture> list = new ArrayList<>();
        
        if(!stack.hasOreDict() && stack.getBaseStack().getItemDamage() != OreDictionary.WILDCARD_VALUE)
        {
            list.add(new ItemTexture(stack, showCount, keepAspect));
            return list;
        }
        
        for(ItemStack iStack : QuestGui.backend().itemVariants(stack))
        {
            BigItemStack bStack = new BigItemStack(iStack);
            bStack.stackSize = stack.stackSize;
            list.add(new ItemTexture(bStack, showCount, keepAspect));
        }
        
        return list;
    }
}

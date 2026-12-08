package info.mudbourn.mmstweaks.golem;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GolemSorting {

    private GolemSorting() {}

    public static boolean hasMatch(
        ItemStack hand,
        Container container
    ) {
        boolean handHoldsItems = hand.has(DataComponents.BUNDLE_CONTENTS) || hand.has(DataComponents.CONTAINER);
        boolean emptySpaces = false;
        boolean shouldPlace = false;

        for (ItemStack stack : container) {
            if (shouldPlace && emptySpaces) {
                return true;
            }

            if (stack.isEmpty()) {
                emptySpaces = true;
                continue;
            }

            if (!handHoldsItems && ItemStack.isSameItem(
                stack,
                hand
            )) {
                shouldPlace = true;
                if (stack.getCount() < stack.getMaxStackSize() && ItemStack.isSameItemSameComponents(
                    stack,
                    hand
                )) {
                    emptySpaces = true;
                    continue;
                }
            }

            if (!shouldPlace && sortsInto(
                stack,
                hand
            )) {
                shouldPlace = true;
            }
        }
        return shouldPlace && emptySpaces;
    }

    private static boolean sortsInto(
        ItemStack stack,
        ItemStack hand
    ) {
        if (stack.has(DataComponents.BUNDLE_CONTENTS) && hand.has(DataComponents.BUNDLE_CONTENTS)) {
            if (!hand.is(Items.BUNDLE)) {
                return ItemStack.isSameItemSameComponents(
                    stack,
                    hand
                );
            }

            return containsAll(
                stack.get(DataComponents.BUNDLE_CONTENTS).itemCopies().toList(),
                hand.get(DataComponents.BUNDLE_CONTENTS).itemCopies().toList()
            );
        }

        if (stack.has(DataComponents.CONTAINER) && hand.has(DataComponents.CONTAINER)) {
            if (!hand.is(Items.SHULKER_BOX)) {
                return ItemStack.isSameItemSameComponents(
                    stack,
                    hand
                );
            }

            return containsAll(
                stack.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().toList(),
                hand.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().toList()
            );
        }
        return false;
    }

    private static boolean containsAll(
        List<ItemStack> held,
        List<ItemStack> wanted
    ) {
        for (ItemStack item : wanted) {
            if (held.stream().noneMatch(other -> ItemStack.isSameItemSameComponents(
                item,
                other
            ))) {
                return false;
            }
        }
        return true;
    }
}

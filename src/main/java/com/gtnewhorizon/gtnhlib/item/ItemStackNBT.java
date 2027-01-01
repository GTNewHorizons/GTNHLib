package com.gtnewhorizon.gtnhlib.item;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.Constants.NBT;

import org.apache.commons.lang3.StringUtils;
import org.intellij.lang.annotations.MagicConstant;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

// spotless:off
/// Utility class for safe and convenient manipulation of [ItemStack] NBT data.
///
/// This class provides two complementary APIs:
/// - **Static methods** – allocation-free, ideal for singular operations or performance-critical code paths
/// - **Instance methods** – allocates one object, ideal for multiple chainable operations for more readable
///   code
///
/// ## Key Features
/// - Automatically initializes [NBTTagCompound] only when needed (on write)
/// - Prevents unnecessary empty NBT compounds on [ItemStack]s
/// - Provides safe default values when reading from missing tags
/// - Supports all common NBT types (primitives, arrays, compounds, lists)
///
/// ## Static vs Instance Usage
/// ### Static API
/// The static methods avoid any additional object allocation and should be preferred in performance-sensitive contexts
/// such as ticking logic, inventory iteration, or rendering.
/// ```java
/// ItemStack stack = ...;
/// // Write values
/// ItemStackNBT.setInteger(stack, "energy", 1000);
/// ItemStackNBT.setBoolean(stack, "active", true);
/// // Read values
/// int energy = ItemStackNBT.getInteger(stack, "energy");
/// boolean active = ItemStackNBT.getBoolean(stack, "active");
/// ```
///
/// ### Instance API
/// The instance API wraps an [ItemStack] and allows method chaining for improved readability. This is slightly
/// less efficient due to object allocation, but often negligible outside hot loops.
/// ```java
/// ItemStack stack = ...;
/// ItemStackNBT.of(stack)
///     .setInteger("energy", 1000)
///     .setInteger("bla", 87)
///     .setInteger("ducks", 55)
///     .setBoolean("active", true);
/// int energy = ItemStackNBT.of(stack).getInteger("energy");
/// ```
///
/// ## Behavior Notes
/// - Getter methods return safe default values when the stack has no NBT data or the key is missing:
///   - Numeric types → `0`
///   - Boolean → `false`
///   - String → empty string
///   - Arrays → empty arrays
///   - Objects → `null` (e.g. [NBTBase])
/// - Setter methods automatically create the underlying [NBTTagCompound] if it does not exist.
/// - [#removeTag(ItemStack, String)] and its instance counterpart will automatically remove the entire compound
///   from the stack if it becomes empty, preventing unnecessary NBT data.
@SuppressWarnings({"unused", "UnstableApiUsage", "UnusedReturnValue"})
@NotNullByDefault
public final class ItemStackNBT {
// spotless:on

    private static final byte[] EMPTY_BYTE_ARRAY = new byte[0];
    private static final int[] EMPTY_INT_ARRAY = new int[0];

    private final ItemStack stack;

    private ItemStackNBT(ItemStack stack) {
        this.stack = stack;
    }

    public static ItemStackNBT of(ItemStack stack) {
        return new ItemStackNBT(Objects.requireNonNull(stack));
    }

    // region instance setters methods

    public ItemStackNBT setTag(String key, NBTBase value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setTag(key, value);
        return this;
    }

    public ItemStackNBT setByte(String key, byte value) {
        ensureInitialized();
        stack.getTagCompound().setByte(key, value);
        return this;
    }

    public ItemStackNBT setShort(String key, short value) {
        ensureInitialized();
        stack.getTagCompound().setShort(key, value);
        return this;
    }

    public ItemStackNBT setInteger(String key, int value) {
        ensureInitialized();
        stack.getTagCompound().setInteger(key, value);
        return this;
    }

    public ItemStackNBT setLong(String key, long value) {
        ensureInitialized();
        stack.getTagCompound().setLong(key, value);
        return this;
    }

    public ItemStackNBT setFloat(String key, float value) {
        ensureInitialized();
        stack.getTagCompound().setFloat(key, value);
        return this;
    }

    public ItemStackNBT setDouble(String key, double value) {
        ensureInitialized();
        stack.getTagCompound().setDouble(key, value);
        return this;
    }

    public ItemStackNBT setString(String key, String value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setString(key, value);
        return this;
    }

    public ItemStackNBT setByteArray(String key, byte[] value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setByteArray(key, value);
        return this;
    }

    public ItemStackNBT setIntArray(String key, int[] value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setIntArray(key, value);
        return this;
    }

    public ItemStackNBT setCompoundTag(String key, NBTTagCompound value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setTag(key, value);
        return this;
    }

    public ItemStackNBT setTagList(String key, NBTTagList value) {
        Objects.requireNonNull(value);
        ensureInitialized();
        stack.getTagCompound().setTag(key, value);
        return this;
    }

    public ItemStackNBT setBoolean(String key, boolean value) {
        ensureInitialized();
        stack.getTagCompound().setBoolean(key, value);
        return this;
    }

    /**
     * Sets the display name for this stack, if the parameter is null or empty it resets the display name of this stack.
     */
    public ItemStackNBT setDisplayName(@Nullable String name) {
        if (StringUtils.isBlank(name)) {
            stack.func_135074_t();
        } else {
            stack.setStackDisplayName(name);
        }
        return this;
    }

    // endregion
    // region instance getter methods

    public Set<String> getKeySet() {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().func_150296_c();
        }
        return Collections.emptySet();
    }

    @MagicConstant(valuesFromClass = Constants.NBT.class)
    public byte getTagId(String key) {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().func_150299_b(key);
        }
        return Constants.NBT.TAG_END;
    }

    public @Nullable NBTBase getTag(String key) {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().getTag(key);
        }
        return null;
    }

    public byte getByte(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150290_f();
        }
        return 0;
    }

    public short getShort(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150289_e();
        }
        return 0;
    }

    public int getInteger(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150287_d();
        }
        return 0;
    }

    public long getLong(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150291_c();
        }
        return 0L;
    }

    public float getFloat(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150288_h();
        }
        return 0.0F;
    }

    public double getDouble(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150286_g();
        }
        return 0.0D;
    }

    public String getString(String key) {
        if (stack.hasTagCompound()) {
            NBTBase tag = stack.getTagCompound().getTag(key);
            return tag != null ? tag.func_150285_a_() : "";
        }
        return "";
    }

    public byte[] getByteArray(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagByteArray ba) {
            return ba.func_150292_c();
        }
        return EMPTY_BYTE_ARRAY;
    }

    public int[] getIntArray(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagIntArray ia) {
            return ia.func_150302_c();
        }
        return EMPTY_INT_ARRAY;
    }

    @Nullable
    public NBTTagCompound getCompoundTag(String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagCompound compound) {
            return compound;
        }
        return null;
    }

    @Nullable
    public NBTTagList getTagList(String key, @MagicConstant(valuesFromClass = Constants.NBT.class) int type) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagList list) {
            // noinspection MagicConstant
            if (list.func_150303_d() == type || list.func_150303_d() == 0) {
                return list;
            }
        }
        return null;
    }

    public boolean getBoolean(String key) {
        return getByte(key) != 0;
    }

    /**
     * Implementation is different from {@link ItemStack#getDisplayName()}, this method returns the display name embeded
     * in the attached NBTTagCompound if any, returns null otherwise.
     */
    @Nullable
    public String getDisplayName() {
        if (stack.hasTagCompound()) {
            final NBTTagCompound nbt = stack.getTagCompound();
            if (nbt.hasKey("display", NBT.TAG_COMPOUND)) {
                final NBTTagCompound display = nbt.getCompoundTag("display");
                if (display.hasKey("Name", NBT.TAG_STRING)) {
                    return display.getString("Name");
                }
            }
        }
        return null;
    }

    // endregion
    // region instance util methods

    public boolean hasKey(String key) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(key);
    }

    public boolean hasKey(String key, @MagicConstant(valuesFromClass = Constants.NBT.class) int type) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(key, type);
    }

    public ItemStackNBT removeTag(String key) {
        if (stack.hasTagCompound()) {
            final NBTTagCompound nbt = stack.getTagCompound();
            nbt.removeTag(key);
            if (nbt.hasNoTags()) {
                stack.setTagCompound(null);
            }
        }
        return this;
    }

    public boolean hasNoTags() {
        return !stack.hasTagCompound() || stack.getTagCompound().hasNoTags();
    }

    @Nullable
    public NBTTagCompound copy() {
        if (stack.hasTagCompound()) {
            return (NBTTagCompound) stack.getTagCompound().copy();
        }
        return null;
    }

    /**
     * Inverts the boolean associated with the key and returns the new value
     */
    public boolean invertBoolean(String key) {
        final boolean b = !getBoolean(key);
        setBoolean(key, b);
        return b;
    }

    /// Non-static version of [#enchant(ItemStack, short, short)]
    /// @return this, for chaining
    @Contract("_, _ -> this")
    public ItemStackNBT enchant(short enchantmentId, short level) {
        enchant(this.stack, enchantmentId, level);
        return this;
    }

    private void ensureInitialized() {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
    }

    // endregion
    // region static setter methods

    public static void setTag(ItemStack stack, String key, NBTBase value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setTag(key, value);
    }

    public static void setByte(ItemStack stack, String key, byte value) {
        ensureInitialized(stack);
        stack.getTagCompound().setByte(key, value);
    }

    public static void setShort(ItemStack stack, String key, short value) {
        ensureInitialized(stack);
        stack.getTagCompound().setShort(key, value);
    }

    public static void setInteger(ItemStack stack, String key, int value) {
        ensureInitialized(stack);
        stack.getTagCompound().setInteger(key, value);
    }

    public static void setLong(ItemStack stack, String key, long value) {
        ensureInitialized(stack);
        stack.getTagCompound().setLong(key, value);
    }

    public static void setFloat(ItemStack stack, String key, float value) {
        ensureInitialized(stack);
        stack.getTagCompound().setFloat(key, value);
    }

    public static void setDouble(ItemStack stack, String key, double value) {
        ensureInitialized(stack);
        stack.getTagCompound().setDouble(key, value);
    }

    public static void setString(ItemStack stack, String key, String value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setString(key, value);
    }

    public static void setByteArray(ItemStack stack, String key, byte[] value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setByteArray(key, value);
    }

    public static void setIntArray(ItemStack stack, String key, int[] value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setIntArray(key, value);
    }

    public static void setCompoundTag(ItemStack stack, String key, NBTTagCompound value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setTag(key, value);
    }

    public static void setTagList(ItemStack stack, String key, NBTTagList value) {
        Objects.requireNonNull(value);
        ensureInitialized(stack);
        stack.getTagCompound().setTag(key, value);
    }

    public static void setBoolean(ItemStack stack, String key, boolean value) {
        ensureInitialized(stack);
        stack.getTagCompound().setBoolean(key, value);
    }

    /**
     * Sets the display name for this stack, if the parameter is null or empty it resets the display name of this stack.
     */
    public static void setDisplayName(ItemStack stack, @Nullable String name) {
        if (StringUtils.isBlank(name)) {
            stack.func_135074_t();
        } else {
            stack.setStackDisplayName(name);
        }
    }

    // endregion
    // region static getter methods

    public static Set<String> getKeySet(ItemStack stack) {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().func_150296_c();
        }
        return Collections.emptySet();
    }

    @MagicConstant(valuesFromClass = Constants.NBT.class)
    public static byte getTagId(ItemStack stack, String key) {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().func_150299_b(key);
        }
        return NBT.TAG_END;
    }

    @Nullable
    public static NBTBase getTag(ItemStack stack, String key) {
        if (stack.hasTagCompound()) {
            return stack.getTagCompound().getTag(key);
        }
        return null;
    }

    public static byte getByte(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150290_f();
        }
        return 0;
    }

    public static short getShort(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150289_e();
        }
        return 0;
    }

    public static int getInteger(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150287_d();
        }
        return 0;
    }

    public static long getLong(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150291_c();
        }
        return 0L;
    }

    public static float getFloat(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150288_h();
        }
        return 0.0F;
    }

    public static double getDouble(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTBase.NBTPrimitive primitive) {
            return primitive.func_150286_g();
        }
        return 0.0D;
    }

    public static String getString(ItemStack stack, String key) {
        if (stack.hasTagCompound()) {
            NBTBase tag = stack.getTagCompound().getTag(key);
            return tag != null ? tag.func_150285_a_() : "";
        }
        return "";
    }

    public static byte[] getByteArray(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagByteArray ba) {
            return ba.func_150292_c();
        }
        return EMPTY_BYTE_ARRAY;
    }

    public static int[] getIntArray(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagIntArray ia) {
            return ia.func_150302_c();
        }
        return EMPTY_INT_ARRAY;
    }

    @Nullable
    public static NBTTagCompound getCompoundTag(ItemStack stack, String key) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagCompound compound) {
            return compound;
        }
        return null;
    }

    @Nullable
    public static NBTTagList getTagList(ItemStack stack, String key,
            @MagicConstant(valuesFromClass = Constants.NBT.class) int type) {
        if (stack.hasTagCompound() && stack.getTagCompound().getTag(key) instanceof NBTTagList list) {
            // noinspection MagicConstant
            if (list.func_150303_d() == type || list.func_150303_d() == 0) {
                return list;
            }
        }
        return null;
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        return getByte(stack, key) != 0;
    }

    /**
     * Implementation is different from {@link ItemStack#getDisplayName()}, this method returns the display name embeded
     * in the attached NBTTagCompound if any, returns null otherwise.
     */
    @Nullable
    public static String getDisplayName(ItemStack stack) {
        if (stack.hasTagCompound()) {
            final NBTTagCompound nbt = stack.getTagCompound();
            if (nbt.hasKey("display", NBT.TAG_COMPOUND)) {
                final NBTTagCompound display = nbt.getCompoundTag("display");
                if (display.hasKey("Name", NBT.TAG_STRING)) {
                    return display.getString("Name");
                }
            }
        }
        return null;
    }

    // endregion
    // region static util methods

    public static boolean hasKey(ItemStack stack, String key) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(key);
    }

    public static boolean hasKey(ItemStack stack, String key,
            @MagicConstant(valuesFromClass = Constants.NBT.class) int type) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey(key, type);
    }

    public static void removeTag(ItemStack stack, String key) {
        if (stack.hasTagCompound()) {
            final NBTTagCompound nbt = stack.getTagCompound();
            nbt.removeTag(key);
            if (nbt.hasNoTags()) {
                stack.setTagCompound(null);
            }
        }
    }

    public static boolean hasNoTags(ItemStack stack) {
        return !stack.hasTagCompound() || stack.getTagCompound().hasNoTags();
    }

    @Nullable
    public static NBTTagCompound copy(ItemStack stack) {
        if (stack.hasTagCompound()) {
            return (NBTTagCompound) stack.getTagCompound().copy();
        }
        return null;
    }

    /**
     * Inverts the boolean associated with the key and returns the new value
     */
    public static boolean invertBoolean(ItemStack stack, String key) {
        ensureInitialized(stack);
        final boolean b = !stack.getTagCompound().getBoolean(key);
        stack.getTagCompound().setBoolean(key, b);
        return b;
    }

    /// Enchants the item with the given enchantment and level. Unlike Minecraft, it doesn't cast the level to a byte.
    /// If the enchantment already exists on the item, the level will be set to the given level.
    ///
    /// This does *not* check if the enchantment is valid for the item, it just applies it.
    ///
    /// @throws IllegalStateException if any of the enchantments on the item are ill-formed.
    public static void enchant(ItemStack stack, short enchantmentId, short level) {
        NBTTagList enchantmentList;
        if (ItemStackNBT.hasKey(stack, "ench")) {
            enchantmentList = ItemStackNBT.getTagList(stack, "ench", NBT.TAG_COMPOUND);

            if (enchantmentList == null) throw new IllegalStateException("Ill-formed `ench` tag on item!");
        } else {
            enchantmentList = new NBTTagList();
            ItemStackNBT.setTagList(stack, "ench", enchantmentList);
        }

        // Search for an existing enchantment with the same ID
        for (var tag : enchantmentList.tagList) {
            if (!(tag instanceof NBTTagCompound tagCompound))
                throw new IllegalStateException("Ill-formed enchantment! Not an NBTTagCompound!");
            // This check is necessary because the default id, if not found, would otherwise be 0. Which is a valid
            // enchantment ID. If a corrupt enchantment tag is present, crashing is preferable to silently eating
            // Protection applied to the item...
            if (!tagCompound.hasKey("id")) throw new IllegalStateException("Ill-formed enchantment! No ID found!");

            // And modify it, if present.
            if (tagCompound.getShort("id") == enchantmentId) {
                tagCompound.setShort("lvl", level);
                return;
            }
        }

        // The tag wasn't present already, add it.
        var enchantmentTag = new NBTTagCompound();
        enchantmentTag.setShort("id", enchantmentId);
        enchantmentTag.setShort("lvl", level);
        enchantmentList.appendTag(enchantmentTag);
    }

    /**
     * This method returns the NBTTagCompound attached to the ItemStack, if it is not present it creates one and returns
     * it. This method defeats the whole point of the api, only use if you absolutely need the NBTTagCompound to exist.
     */
    public static NBTTagCompound get(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    private static void ensureInitialized(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
    }
    // endregion
}

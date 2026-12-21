// SPDX-License-Identifier: GPL-2.0
/*
 * MediaTek uniperf interface.
 *
 * The vendor.mediatek.hardware.uniperf HAL talks to this device on newer MTK
 * vendor images. The command set is not published, so the driver keeps a ring
 * of the commands it does not recognise and prints them in /proc/uniperf.
 * Run the vendor HAL once, read that file, and the ABI can be completed
 * without guessing.
 */
#define pr_fmt(fmt) "uniperf: " fmt

#include <linux/module.h>
#include <linux/kernel.h>
#include <linux/fs.h>
#include <linux/miscdevice.h>
#include <linux/uaccess.h>
#include <linux/proc_fs.h>
#include <linux/seq_file.h>
#include <linux/spinlock.h>
#include <linux/mutex.h>
#include <linux/string.h>

#include "uniperf.h"

#define UNIPERF_UNKNOWN_MAX 16

struct uniperf_unknown {
	unsigned int cmd;
	unsigned int count;
};

static struct uniperf_unknown unknown[UNIPERF_UNKNOWN_MAX];
static unsigned int unknown_next;
static DEFINE_SPINLOCK(unknown_lock);

static struct uniperf_cmd last_hint;
static DEFINE_MUTEX(hint_lock);
static unsigned long hint_count;

static void note_unknown(unsigned int cmd)
{
	unsigned int i;
	unsigned long flags;

	spin_lock_irqsave(&unknown_lock, flags);
	for (i = 0; i < UNIPERF_UNKNOWN_MAX; i++) {
		if (unknown[i].count && unknown[i].cmd == cmd) {
			unknown[i].count++;
			spin_unlock_irqrestore(&unknown_lock, flags);
			return;
		}
	}

	i = unknown_next;
	unknown_next = (unknown_next + 1) % UNIPERF_UNKNOWN_MAX;
	unknown[i].cmd = cmd;
	unknown[i].count = 1;
	spin_unlock_irqrestore(&unknown_lock, flags);

	pr_info("unknown ioctl 0x%08x type 0x%02x nr %u size %u dir %u\n",
		cmd, _IOC_TYPE(cmd), _IOC_NR(cmd), _IOC_SIZE(cmd), _IOC_DIR(cmd));
}

static long uniperf_ioctl(struct file *file, unsigned int cmd,
			  unsigned long arg)
{
	struct uniperf_cmd c;
	u32 version = UNIPERF_VERSION;

	switch (cmd) {
	case UNIPERF_GET_VERSION:
		if (copy_to_user((void __user *)arg, &version, sizeof(version)))
			return -EFAULT;
		return 0;

	case UNIPERF_GET_FPSGO:
		memset(&c, 0, sizeof(c));
		c.cmd = 1;
		if (copy_to_user((void __user *)arg, &c, sizeof(c)))
			return -EFAULT;
		return 0;

	case UNIPERF_SET_HINT:
		if (copy_from_user(&c, (void __user *)arg, sizeof(c)))
			return -EFAULT;
		mutex_lock(&hint_lock);
		last_hint = c;
		hint_count++;
		mutex_unlock(&hint_lock);
		return 0;

	case UNIPERF_GET_HINT:
		mutex_lock(&hint_lock);
		c = last_hint;
		mutex_unlock(&hint_lock);
		if (copy_to_user((void __user *)arg, &c, sizeof(c)))
			return -EFAULT;
		return 0;
	}

	note_unknown(cmd);
	return -ENOTTY;
}

static const struct file_operations uniperf_fops = {
	.owner		= THIS_MODULE,
	.unlocked_ioctl	= uniperf_ioctl,
#ifdef CONFIG_COMPAT
	.compat_ioctl	= uniperf_ioctl,
#endif
};

static struct miscdevice uniperf_dev = {
	.minor	= MISC_DYNAMIC_MINOR,
	.name	= "uniperf",
	.fops	= &uniperf_fops,
	.mode	= 0666,
};

static int uniperf_show(struct seq_file *m, void *v)
{
	unsigned int i;
	unsigned long flags;

	seq_printf(m, "version 0x%08x\n", UNIPERF_VERSION);
	seq_printf(m, "hints %lu\n", hint_count);
	seq_printf(m, "last hint %u %d %d %d %d\n", last_hint.cmd,
		   last_hint.arg0, last_hint.arg1, last_hint.arg2,
		   last_hint.arg3);

	seq_puts(m, "unknown:\n");
	spin_lock_irqsave(&unknown_lock, flags);
	for (i = 0; i < UNIPERF_UNKNOWN_MAX; i++) {
		if (!unknown[i].count)
			continue;
		seq_printf(m, "  0x%08x count %u type 0x%02x nr %u size %u dir %u\n",
			   unknown[i].cmd, unknown[i].count,
			   _IOC_TYPE(unknown[i].cmd), _IOC_NR(unknown[i].cmd),
			   _IOC_SIZE(unknown[i].cmd), _IOC_DIR(unknown[i].cmd));
	}
	spin_unlock_irqrestore(&unknown_lock, flags);
	return 0;
}

static int uniperf_proc_open(struct inode *inode, struct file *file)
{
	return single_open(file, uniperf_show, NULL);
}

static const struct file_operations uniperf_proc_fops = {
	.owner		= THIS_MODULE,
	.open		= uniperf_proc_open,
	.read		= seq_read,
	.llseek		= seq_lseek,
	.release	= single_release,
};

static int __init uniperf_init(void)
{
	int ret;

	ret = misc_register(&uniperf_dev);
	if (ret) {
		pr_err("misc_register failed: %d\n", ret);
		return ret;
	}

	if (!proc_create("uniperf", 0444, NULL, &uniperf_proc_fops))
		pr_warn("proc_create failed, no /proc/uniperf\n");

	pr_info("ready, /dev/uniperf\n");
	return 0;
}

static void __exit uniperf_exit(void)
{
	remove_proc_entry("uniperf", NULL);
	misc_deregister(&uniperf_dev);
}

module_init(uniperf_init);
module_exit(uniperf_exit);

MODULE_LICENSE("GPL v2");
MODULE_DESCRIPTION("MediaTek uniperf interface");

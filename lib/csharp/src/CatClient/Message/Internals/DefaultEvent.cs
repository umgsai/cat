using System;
using Com.Dianping.Cat.Message.Spi;

namespace Com.Dianping.Cat.Message.Internals
{
    public class DefaultEvent : AbstractMessage, IEvent
    {
        private IMessageManager _mManager;

        public DefaultEvent(String type, String name) : base(type, name)
        {
        }

        public DefaultEvent(string type, string name, IMessageManager manager) : base(type, name)
        {
            _mManager = manager;
        }

        public override void Complete()
        {
            try
            {
                base.Complete();

                if (_mManager != null && _mManager.ThreadLocalMessageTree.Message == null)
                {
                    _mManager.Add(this);
                }
            }
            catch (Exception ex)
            {
                Cat.RecordException(ex);
            }
        }
    }
}
import { frame, parse } from './realtime.service';

describe('STOMP frames', () => {
  it('builds frames terminated by NUL', () => {
    const f = frame('SUBSCRIBE', { id: 'chat', destination: '/user/queue/chat' });
    expect(f).toBe('SUBSCRIBE\nid:chat\ndestination:/user/queue/chat\n\n\0');
  });

  it('parses a MESSAGE frame with headers and JSON body', () => {
    const raw = 'MESSAGE\nsubscription:chat\ndestination:/user/queue/chat\ncontent-type:application/json\n\n{"id":5,"body":"hi: there"}';
    const f = parse(raw)!;
    expect(f.command).toBe('MESSAGE');
    expect(f.headers['subscription']).toBe('chat');
    expect(JSON.parse(f.body)).toEqual({ id: 5, body: 'hi: there' });
  });

  it('ignores heart-beat newlines and empty chunks', () => {
    expect(parse('\n')).toBeNull();
    expect(parse('')).toBeNull();
    expect(parse('\nCONNECTED\nversion:1.2\n\n')!.command).toBe('CONNECTED');
  });
});

import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { Err, Loading, Msg } from '../components/Alert.jsx';

export default function Settings() {
  const [data, setData] = useState(null);
  const [vals, setVals] = useState({});
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  useEffect(() => { api('/admin/settings').then((d) => { setData(d); setVals(d.values); }).catch((e) => setErr(e.message)); }, []);
  if (!data) return err ? <Err text={err} /> : <Loading />;

  const save = async (e) => {
    e.preventDefault(); setMsg(''); setErr('');
    try { await api('/admin/settings', { method: 'PUT', body: vals }); setMsg('Đã lưu cấu hình'); } catch (x) { setErr(x.message); }
  };
  const keys = Object.keys(data.labels);
  return (
    <>
      <h1>Cấu hình hệ thống</h1>
      <Msg text={msg} /><Err text={err} />
      <form className="card" style={{ maxWidth: 820 }} onSubmit={save}>
        <div className="grid2">
          {keys.map((k) => (
            <div key={k} className={(vals[k] || '').length > 40 ? 'full' : ''}>
              <label>{data.labels[k]}</label>
              <input value={vals[k] ?? ''} onChange={(e) => setVals({ ...vals, [k]: e.target.value })} />
            </div>
          ))}
        </div>
        <div style={{ marginTop: 14 }}><button className="btn p" type="submit">Lưu cấu hình</button></div>
      </form>
    </>
  );
}
